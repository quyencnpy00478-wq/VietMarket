package com.vietmarket.service;

import com.vietmarket.dto.CartItem;
import com.vietmarket.entity.Product;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.repository.ProductRepository;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Giỏ hàng lưu trong SESSION (không lưu DB).
 * Cấu trúc: Map<productId, quantity> được giữ trong session attribute "cart".
 *
 * ------------------------------------------------------------------
 * SỬA LỖI QUAN TRỌNG: "bấm giảm xuống -4 sản phẩm vẫn cho tính tiền"
 *
 * Nguyên nhân gốc: cộng số lượng bằng phép cộng int thường.
 *   int current = 5;
 *   int quantity = 2147483647;          // client gửi lên
 *   int newQty = current + quantity;    // TRÀN SỐ -> -2147483644
 *   if (newQty > p.getQuantity()) ...   // -2147483644 > 6 là FALSE -> LỌT QUA
 *   cart.put(productId, -2147483644);   // giỏ hàng chứa số âm
 *
 * Hậu quả: giỏ hiển thị số lượng âm, thành tiền âm
 * (-72.799.695.531.570.000 ₫), và khi bấm đặt hàng thì MySQL báo
 * "Out of range value for column 'total_amount'" -> lỗi 500.
 *
 * Cách sửa (3 lớp bảo vệ):
 *   1. Kiểm tra số lượng đầu vào nằm trong 1..MAX_TRONG_MỘT_DÒNG.
 *   2. Cộng bằng long rồi mới so sánh với tồn kho (không tràn int).
 *   3. Đọc giỏ ra cũng kiểm tra lại: phần tử âm/vượt tồn kho bị loại bỏ,
 *      nên giỏ đã bị hỏng từ trước (trong session cũ) tự phục hồi.
 * ------------------------------------------------------------------
 */
@Service
@RequiredArgsConstructor
public class CartService {

    private static final String SESSION_KEY = "cart";
    private static final String BUY_NOW_KEY = "buyNow";

    public record BuyNow(UUID token, Long productId, int quantity) implements Serializable {}

    /** Số lượng tối đa cho một dòng hàng - chặn cả trường hợp client gửi số khổng lồ. */
    public static final int MAX_QTY_PER_LINE = 999;

    private final ProductRepository productRepository;

    @SuppressWarnings("unchecked")
    private Map<Long, Integer> rawCart(HttpSession session) {
        Object obj = session.getAttribute(SESSION_KEY);
        if (obj instanceof Map<?, ?> map) {
            return (Map<Long, Integer>) map;
        }
        Map<Long, Integer> cart = new LinkedHashMap<>();
        session.setAttribute(SESSION_KEY, cart);
        return cart;
    }

    /**
     * Thêm sản phẩm vào giỏ.
     * Kiểm tra: sản phẩm tồn tại, còn hàng, số lượng hợp lệ và không vượt tồn kho.
     */
    public void add(HttpSession session, Long productId, int quantity) {
        Product p = purchasableProduct(productId, quantity);
        Map<Long, Integer> cart = rawCart(session);
        int current = cart.getOrDefault(productId, 0);

        // Cộng bằng long để KHÔNG tràn số nguyên (xem chú thích đầu class).
        long newQty = (long) current + (long) quantity;

        if (newQty > p.getQuantity()) {
            throw new BusinessException("Chỉ còn " + p.getQuantity() + " sản phẩm trong kho"
                    + (current > 0 ? " (bạn đã có " + current + " trong giỏ)" : ""));
        }
        if (newQty > MAX_QTY_PER_LINE) {
            throw new BusinessException("Số lượng tối đa cho mỗi sản phẩm là " + MAX_QTY_PER_LINE);
        }

        cart.put(productId, (int) newQty);
        session.setAttribute(SESSION_KEY, cart);
    }

    public BuyNow prepareBuyNow(HttpSession session, Long productId, int quantity) {
        singlePurchase(productId, quantity);
        var selection = new BuyNow(UUID.randomUUID(), productId, quantity);
        session.setAttribute(BUY_NOW_KEY, selection);
        return selection;
    }

    public BuyNow requireBuyNow(HttpSession session, UUID token) {
        if (session.getAttribute(BUY_NOW_KEY) instanceof BuyNow selection && selection.token().equals(token)) {
            return selection;
        }
        throw new BusinessException("Lựa chọn mua ngay đã hết hiệu lực. Hãy chọn lại sản phẩm.");
    }

    public void finishBuyNow(HttpSession session, BuyNow selection) {
        if (selection.equals(session.getAttribute(BUY_NOW_KEY))) {
            session.removeAttribute(BUY_NOW_KEY);
        }
    }

    public CartItem singlePurchase(Long productId, int quantity) {
        Product product = purchasableProduct(productId, quantity);
        if (quantity > product.getQuantity()) {
            throw new BusinessException("Chỉ còn " + product.getQuantity() + " sản phẩm trong kho");
        }
        return toItem(product, quantity);
    }

    private Product purchasableProduct(Long productId, int quantity) {
        if (quantity < 1) {
            throw new BusinessException("Số lượng phải ít nhất là 1");
        }
        if (quantity > MAX_QTY_PER_LINE) {
            throw new BusinessException("Số lượng tối đa cho mỗi sản phẩm là " + MAX_QTY_PER_LINE);
        }

        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new BusinessException("Sản phẩm không tồn tại"));

        if (!p.isAvailable()) {
            throw new BusinessException("Sản phẩm \"" + p.getName() + "\" đã hết hàng hoặc ngừng bán");
        }

        return p;
    }

    private CartItem toItem(Product p, int quantity) {
        return new CartItem(p.getId(), p.getName(), p.getMainImage(), p.getPrice(),
                quantity, p.getQuantity(), p.getSeller().getId(), p.getSeller().getFullName());
    }

    /**
     * Cập nhật số lượng cho một dòng hàng.
     *
     * Số lượng <= 0 thì XÓA dòng đó khỏi giỏ (hành vi chuẩn của mọi sàn TMĐT:
     * giảm về 0 là bỏ sản phẩm). Không bao giờ ghi số âm vào giỏ.
     */
    public void update(HttpSession session, Long productId, int quantity) {
        Map<Long, Integer> cart = rawCart(session);
        if (!cart.containsKey(productId)) {
            return;
        }
        if (quantity <= 0) {
            cart.remove(productId);
            session.setAttribute(SESSION_KEY, cart);
            return;
        }
        if (quantity > MAX_QTY_PER_LINE) {
            throw new BusinessException("Số lượng tối đa cho mỗi sản phẩm là " + MAX_QTY_PER_LINE);
        }

        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new BusinessException("Sản phẩm không tồn tại"));

        if (!p.isAvailable()) {
            cart.remove(productId);
            session.setAttribute(SESSION_KEY, cart);
            throw new BusinessException("Sản phẩm \"" + p.getName() + "\" đã hết hàng, đã bỏ khỏi giỏ");
        }
        if (quantity > p.getQuantity()) {
            throw new BusinessException("Chỉ còn " + p.getQuantity() + " sản phẩm trong kho");
        }
        cart.put(productId, quantity);
        session.setAttribute(SESSION_KEY, cart);
    }

    public void remove(HttpSession session, Long productId) {
        Map<Long, Integer> cart = rawCart(session);
        cart.remove(productId);
        session.setAttribute(SESSION_KEY, cart);
    }

    public void clear(HttpSession session) {
        session.removeAttribute(SESSION_KEY);
    }

    /**
     * Chuyển giỏ hàng thô thành danh sách CartItem đầy đủ thông tin để hiển thị.
     *
     * Tự loại bỏ:
     *  - sản phẩm đã bị xóa khỏi DB
     *  - dòng có số lượng <= 0 (dữ liệu hỏng)
     *  - dòng vượt tồn kho hiện tại -> tự giảm về đúng tồn kho
     *  - sản phẩm đã hết hàng / bị ẩn
     * Nhờ vậy giỏ hàng luôn ở trạng thái tính tiền được.
     */
    public List<CartItem> getItems(HttpSession session) {
        Map<Long, Integer> cart = rawCart(session);
        List<CartItem> items = new ArrayList<>();
        List<Long> toRemove = new ArrayList<>();
        boolean changed = false;

        for (Map.Entry<Long, Integer> e : cart.entrySet()) {
            Integer qty = e.getValue();
            if (qty == null || qty <= 0) {
                toRemove.add(e.getKey());
                changed = true;
                continue;
            }
            Product p = productRepository.findById(e.getKey()).orElse(null);
            if (p == null || !p.isAvailable()) {
                toRemove.add(e.getKey());
                changed = true;
                continue;
            }
            int safeQty = qty;
            if (safeQty > p.getQuantity()) {
                safeQty = p.getQuantity();
                e.setValue(safeQty);
                changed = true;
            }
            items.add(toItem(p, safeQty));
        }
        toRemove.forEach(cart::remove);
        if (changed) {
            session.setAttribute(SESSION_KEY, cart);
        }
        return items;
    }

    /** Tổng tiền hàng (chưa gồm phí ship). Luôn >= 0. */
    public BigDecimal getTotal(HttpSession session) {
        BigDecimal total = getItems(session).stream()
                .map(CartItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return total.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : total;
    }

    /** Tổng số món (để hiện badge trên header). Luôn >= 0. */
    public int getCount(HttpSession session) {
        int sum = rawCart(session).values().stream()
                .filter(v -> v != null && v > 0)
                .mapToInt(Integer::intValue)
                .sum();
        return Math.max(sum, 0);
    }

    public boolean isEmpty(HttpSession session) {
        return getItems(session).isEmpty();
    }
}
