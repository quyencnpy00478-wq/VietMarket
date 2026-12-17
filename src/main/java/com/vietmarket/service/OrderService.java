package com.vietmarket.service;

import com.vietmarket.util.Provinces;
import org.springframework.web.multipart.MultipartFile;
import com.vietmarket.dto.CartItem;
import com.vietmarket.dto.CheckoutForm;
import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Nghiệp vụ đơn hàng: đặt hàng, đổi trạng thái, hủy đơn.
 *
 * Điểm quan trọng: khi giỏ có sản phẩm của NHIỀU người bán,
 * ta tách thành nhiều đơn (mỗi người bán một đơn) để dễ vận chuyển.
 */
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CartService cartService;
    private final AddressRepository addressRepository;
    private final NotificationService notificationService;
    private final EmailService emailService;
    private final AdminAuditService adminAuditService;

    private final OrderEvidenceStorage evidenceStorage;

    @PersistenceContext
    private EntityManager entityManager;

    /** Phí vận chuyển mặc định (mô phỏng). */
    public static final BigDecimal SHIPPING_FEE = new BigDecimal("30000");

    /**
     * Đặt hàng từ giỏ hiện tại.
     * @return danh sách đơn vừa tạo
     */
    @Transactional
    public List<Order> placeOrder(User buyer, CheckoutForm form, HttpSession session) {
        List<Order> created = createOrders(buyer, form, cartService.getItems(session));
        cartService.clear(session);
        return created;
    }

    @Transactional
    public List<Order> placeBuyNowOrder(User buyer, CheckoutForm form, CartService.BuyNow selection) {
        CartItem item = cartService.singlePurchase(selection.productId(), selection.quantity());
        return createOrders(buyer, form, List.of(item));
    }

    private List<Order> createOrders(User buyer, CheckoutForm form, List<CartItem> items) {
        if (items.isEmpty()) {
            throw new BusinessException("Giỏ hàng đang trống, không thể đặt hàng");
        }

        Provinces.requireWard(form.getProvince(), form.getWard());

        // Nhóm sản phẩm theo người bán
        Map<Long, List<CartItem>> bySeller = new LinkedHashMap<>();
        for (CartItem item : items) {
            bySeller.computeIfAbsent(item.getSellerId(), k -> new ArrayList<>()).add(item);
        }

        List<Order> created = new ArrayList<>();

        for (Map.Entry<Long, List<CartItem>> entry : bySeller.entrySet()) {
            Long sellerId = entry.getKey();
            List<CartItem> sellerItems = entry.getValue();

            Order order = new Order();
            order.setCode(generateCode());
            order.setBuyer(buyer);
            // Lấy người bán từ sản phẩm đầu tiên của nhóm
            Product firstProduct = productRepository.findById(sellerItems.get(0).getProductId())
                    .orElseThrow(() -> new BusinessException("Sản phẩm không còn tồn tại"));
            order.setSeller(firstProduct.getSeller());

            order.setReceiverName(form.getReceiverName().trim());
            order.setReceiverPhone(form.getReceiverPhone().trim());
            order.setShippingAddress(form.getAddress().trim() + ", " + form.getWard() + ", " + form.getProvince());
            order.setNote(form.getNote());
            order.setPaymentMethod(form.getPaymentMethod());
            order.setStatus(OrderStatus.PENDING);
            order.setShippingFee(SHIPPING_FEE);

            BigDecimal total = BigDecimal.ZERO;

            for (CartItem item : sellerItems) {
                // ------------------------------------------------------------------
                // CHỐT CHẶN SỐ LƯỢNG Ở TẦNG SERVER (không tin dữ liệu từ client).
                //
                // Nếu giỏ hàng chứa số lượng <= 0 (do dữ liệu cũ bị tràn số, hoặc
                // client cố tình gửi lên), phải chặn NGAY, không được tính tiền.
                // Trước đây chỉ kiểm tra "tồn kho < số lượng" nên số âm luôn lọt qua,
                // dẫn tới tổng tiền âm và MySQL báo "Out of range value".
                // ------------------------------------------------------------------
                if (item.getQuantity() <= 0) {
                    throw new BusinessException("Số lượng sản phẩm \"" + item.getName()
                            + "\" không hợp lệ. Vui lòng mở giỏ hàng và nhập lại số lượng.");
                }
                if (item.getQuantity() > CartService.MAX_QTY_PER_LINE) {
                    throw new BusinessException("Số lượng sản phẩm \"" + item.getName()
                            + "\" vượt quá giới hạn " + CartService.MAX_QTY_PER_LINE);
                }

                Product p = productRepository.findById(item.getProductId())
                        .orElseThrow(() -> new BusinessException("Sản phẩm \"" + item.getName() + "\" không còn tồn tại"));

                // Kiểm tra lại tồn kho đã khóa trước khi tạo dòng đơn.
                entityManager.refresh(p, LockModeType.PESSIMISTIC_WRITE);
                if (!p.isAvailable()) {
                    throw new BusinessException("Sản phẩm \"" + p.getName() + "\" vừa hết hàng, vui lòng bỏ khỏi giỏ");
                }
                if (p.getQuantity() < item.getQuantity()) {
                    throw new BusinessException("Sản phẩm \"" + p.getName() + "\" chỉ còn "
                            + p.getQuantity() + " cái");
                }

                // Trừ tồn kho
                p.setQuantity(p.getQuantity() - item.getQuantity());
                if (p.getQuantity() == 0) {
                    p.setStatus(ProductStatus.SOLD);
                }
                productRepository.save(p);

                OrderDetail d = new OrderDetail();
                d.setOrder(order);
                d.setProduct(p);
                d.setProductName(p.getName());
                d.setProductImage(p.getMainImage());
                d.setUnitPrice(p.getPrice());
                d.setQuantity(item.getQuantity());
                order.getDetails().add(d);

                total = total.add(d.getSubtotal());
            }

            order.setTotalAmount(total);
            Order saved = orderRepository.save(order);
            created.add(saved);

            // Thông báo cho người bán
            notificationService.push(saved.getSeller(),
                    "Đơn hàng mới " + saved.getCode(),
                    buyer.getFullName() + " vừa đặt " + saved.getTotalQuantity() + " sản phẩm",
                    "/orders/" + saved.getId());

            // Gửi email: xác nhận cho người mua, báo đơn mới cho người bán
            emailService.sendOrderToBuyer(saved);
            emailService.sendOrderToSeller(saved);
        }

        // Lưu địa chỉ nếu người dùng chọn
        if (form.isSaveAddress()) {
            Address addr = new Address();
            addr.setUser(buyer);
            addr.setFullName(form.getReceiverName().trim());
            addr.setPhone(form.getReceiverPhone().trim());
            addr.setProvince(form.getProvince());
            addr.setWard(form.getWard());
            addr.setDetail(form.getAddress().trim());
            addr.setDefaultAddress(addressRepository.countByUserId(buyer.getId()) == 0);
            addressRepository.save(addr);
        }

        return created;
    }

    public Order findById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Đơn hàng không tồn tại"));
    }

    /** Chỉ người mua hoặc người bán của đơn mới được xem. */
    public Order findForUser(Long id, User user) {
        Order o = findById(id);
        if (!o.getBuyer().getId().equals(user.getId())
                && !o.getSeller().getId().equals(user.getId())
                && !user.isAdmin()) {
            throw new ForbiddenException("Bạn không có quyền xem đơn hàng này");
        }
        return o;
    }

    public List<Order> ofBuyer(Long buyerId) {
        return orderRepository.findByBuyerIdOrderByCreatedAtDesc(buyerId);
    }

    public List<Order> ofSeller(Long sellerId) {
        return orderRepository.findBySellerIdOrderByCreatedAtDesc(sellerId);
    }

    @Transactional
    public void uploadEvidence(Long id, User actor, MultipartFile video) {
        Order order = orderRepository.findForStatusUpdate(id)
                .orElseThrow(() -> new NotFoundException("Đơn hàng không tồn tại"));
        boolean seller = order.getSeller().getId().equals(actor.getId());
        boolean buyer = order.getBuyer().getId().equals(actor.getId());
        if (!seller && !buyer) {
            throw new ForbiddenException("Chỉ người mua và người bán của đơn được tải video.");
        }
        if (seller ? !canUploadPacking(order) : !canUploadUnboxing(order)) {
            throw new BusinessException("Chưa đến bước tải video hoặc đơn đã có video của bạn.");
        }
        if (order.getDeliveryRecordedAt() == null && canUploadUnboxingForStatus(order)) {
            order.setDeliveryRecordedAt(order.getUpdatedAt());
        }
        String key = evidenceStorage.store(video);
        if (seller) {
            order.setPackingVideo(key);
        } else {
            order.setUnboxingVideo(key);
        }
    }

    public boolean canUploadPacking(Order order) {
        return order.getPackingVideo() == null && switch (order.getStatus()) {
            case CONFIRMED, SHIPPING, DELIVERED, COMPLETED -> true;
            default -> false;
        };
    }

    public boolean canUploadUnboxing(Order order) {
        return order.getUnboxingVideo() == null && canUploadUnboxingForStatus(order);
    }

    private boolean canUploadUnboxingForStatus(Order order) {
        return order.getStatus() == OrderStatus.DELIVERED || order.getStatus() == OrderStatus.COMPLETED;
    }

    /**
     * Đổi trạng thái đơn.
     * Người bán được: CONFIRMED -> SHIPPING -> DELIVERED.
     * Người mua được: DELIVERED -> COMPLETED (xác nhận đã nhận hàng).
     */
    @Transactional
    public void changeStatus(Long orderId, OrderStatus newStatus, User actor) {
        Order o = orderRepository.findForStatusUpdate(orderId)
                .orElseThrow(() -> new NotFoundException("Đơn hàng không tồn tại"));
        boolean isSeller = o.getSeller().getId().equals(actor.getId());
        boolean isBuyer = o.getBuyer().getId().equals(actor.getId());

        if (!isSeller && !isBuyer && !actor.isAdmin()) {
            throw new ForbiddenException("Bạn không có quyền thay đổi đơn hàng này");
        }

        OrderStatus current = o.getStatus();
        if (current == OrderStatus.CANCELLED || current == OrderStatus.COMPLETED) {
            throw new BusinessException("Đơn hàng đã kết thúc, không thể đổi trạng thái");
        }

        // Kiểm tra luồng hợp lệ.
        //
        // SỬA LỖI: trước đây mỗi bước đều bắt buộc isSeller/isBuyer nên ADMIN —
        // dù đã được phép đi tới đây — KHÔNG BAO GIỜ đổi được trạng thái đơn,
        // bấm nút chỉ nhận lại đúng trạng thái cũ mà không có thông báo rõ ràng.
        // Nay: người đúng vai trò thao tác được như cũ, ADMIN được thay mặt cả
        // hai bên nhưng vẫn phải đi ĐÚNG THỨ TỰ (không nhảy cóc PENDING -> COMPLETED).
        boolean isAdmin = actor.isAdmin();

        boolean valid = switch (newStatus) {
            case CONFIRMED -> (isSeller || isAdmin) && current == OrderStatus.PENDING;
            case SHIPPING -> (isSeller || isAdmin) && current == OrderStatus.CONFIRMED;
            case DELIVERED -> (isSeller || isAdmin) && current == OrderStatus.SHIPPING;
            case COMPLETED -> (isBuyer || isAdmin) && current == OrderStatus.DELIVERED;
            case CANCELLED -> current.canCancel() && (isSeller || isBuyer || isAdmin);
            default -> false;
        };

        if (!valid) {
            throw new BusinessException("Không thể chuyển từ \"" + current.getLabel()
                    + "\" sang \"" + newStatus.getLabel() + "\"");
        }

        if ((newStatus == OrderStatus.SHIPPING || newStatus == OrderStatus.DELIVERED) && o.getPackingVideo() == null) {
            throw new BusinessException("Người bán phải tải video đóng gói trước khi bắt đầu giao hàng.");
        }
        if (newStatus == OrderStatus.COMPLETED && o.getUnboxingVideo() == null) {
            throw new BusinessException("Người mua phải tải video mở kiện trước khi xác nhận đã nhận hàng.");
        }
        if (newStatus == OrderStatus.DELIVERED || newStatus == OrderStatus.COMPLETED) {
            o.setDeliveryRecordedAt(LocalDateTime.now());
        }
        o.setStatus(newStatus);
        orderRepository.save(o);
        adminAuditService.record(actor, "UPDATE_ORDER_STATUS", "ORDER", orderId,
                "Đổi trạng thái đơn " + o.getCode() + " từ " + current.getLabel() + " sang " + newStatus.getLabel());


        // Hoàn tồn kho nếu hủy
        if (newStatus == OrderStatus.CANCELLED) {
            for (OrderDetail d : o.getDetails()) {
                Product p = d.getProduct();
                if (p != null) {
                    entityManager.refresh(p, LockModeType.PESSIMISTIC_WRITE);
                    p.setQuantity(p.getQuantity() + d.getQuantity());
                    if (p.getStatus() == ProductStatus.SOLD) {
                        p.setStatus(ProductStatus.AVAILABLE);
                    }
                    productRepository.save(p);
                }
            }
        }

        // Thông báo cho bên còn lại
        User notifyTo = isSeller ? o.getBuyer() : o.getSeller();
        notificationService.push(notifyTo,
                "Đơn " + o.getCode() + " cập nhật",
                "Trạng thái mới: " + newStatus.getLabel(),
                "/orders/" + o.getId());
        emailService.sendOrderStatus(o, notifyTo, newStatus);
    }

    /** Sinh mã đơn duy nhất: VM + yyyyMMdd + 4 ký tự ngẫu nhiên. */
    private String generateCode() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String rand = UUID.randomUUID().toString().replace("-", "").substring(0, 4).toUpperCase();
        return "VM" + date + rand;
    }

    public long countAll() {
        return orderRepository.count();
    }

    public BigDecimal totalRevenue() {
        BigDecimal v = orderRepository.sumTotalRevenue();
        return v == null ? BigDecimal.ZERO : v;
    }
}
