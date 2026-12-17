package com.vietmarket.service;

import com.vietmarket.dto.ProductForm;
import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.*;
import com.vietmarket.util.Provinces;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Nghiệp vụ sản phẩm: đăng bán, sửa, xóa, tìm kiếm/lọc, duyệt/ẩn.
 */
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final FavoriteRepository favoriteRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final ExchangeItemRepository exchangeItemRepository;
    private final ExchangeRequestRepository exchangeRequestRepository;
    private final ConversationRepository conversationRepository;
    private final EmailService emailService;
    private final SupportTicketRepository supportTicketRepository;
    private final ProductVariantRepository productVariantRepository;

    public Product findById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Sản phẩm không tồn tại hoặc đã bị xóa"));
    }

    /** Tăng lượt xem (gọi khi mở trang chi tiết). */
    @Transactional
    public void increaseView(Long id) {
        Product p = findById(id);
        p.setViewCount(p.getViewCount() == null ? 1 : p.getViewCount() + 1);
        productRepository.save(p);
    }

    /**
     * Tìm kiếm + lọc + sắp xếp + phân trang.
     * sort: "newest" | "price-asc" | "price-desc" | "popular"
     */
    public Page<Product> search(String keyword, Long categoryId, String province,
                                BigDecimal minPrice, BigDecimal maxPrice,
                                ProductCondition condition, TradeType tradeType,
                                ProductStatus status, String sort, int page, int size) {

        Sort sortSpec = switch (sort == null ? "newest" : sort) {
            case "price-asc" -> Sort.by(Sort.Direction.ASC, "price");
            case "price-desc" -> Sort.by(Sort.Direction.DESC, "price");
            case "popular" -> Sort.by(Sort.Direction.DESC, "viewCount");
            case "name-asc" -> Sort.by(Sort.Direction.ASC, "name");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };

        Pageable pageable = PageRequest.of(Math.max(0, Math.min(page, Integer.MAX_VALUE / size)), size, sortSpec.and(Sort.by("id")));

        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        String prov = (province == null || province.isBlank()) ? null : province;

        return productRepository.search(kw, categoryId, prov, minPrice, maxPrice,
                condition, tradeType, status, pageable);
    }

    /**
     * Tìm kiếm cho SÀN TRAO ĐỔI: chỉ lấy sản phẩm có hình thức EXCHANGE hoặc BOTH.
     * Dùng cho trang /exchange.
     */
    public Page<Product> searchExchange(String keyword, Long categoryId, String province,
                                        String sort, int page, int size) {
        Sort sortSpec = switch (sort == null ? "newest" : sort) {
            case "price-asc" -> Sort.by(Sort.Direction.ASC, "price");
            case "price-desc" -> Sort.by(Sort.Direction.DESC, "price");
            case "popular" -> Sort.by(Sort.Direction.DESC, "viewCount");
            case "name-asc" -> Sort.by(Sort.Direction.ASC, "name");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
        Pageable pageable = PageRequest.of(Math.max(0, Math.min(page, Integer.MAX_VALUE / size)), size, sortSpec.and(Sort.by("id")));
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        String prov = (province == null || province.isBlank()) ? null : province;
        return productRepository.searchExchange(kw, categoryId, prov, pageable);
    }

    /** Sản phẩm mới nhất cho trang chủ. */
    public List<Product> latest() {
        return productRepository.findTop8ByStatusOrderByCreatedAtDesc(ProductStatus.AVAILABLE);
    }

    public List<Product> featured() {
        return productRepository.findTop8ByFeaturedTrueAndStatusOrderByCreatedAtDesc(ProductStatus.AVAILABLE);
    }

    public List<Product> exchanging() {
        return productRepository.findTop8ByTradeTypeInAndStatusOrderByCreatedAtDesc(
                List.of(TradeType.EXCHANGE, TradeType.BOTH), ProductStatus.AVAILABLE);
    }

    public List<Product> bestSelling() {
        return productRepository.findTop8ByStatusOrderByViewCountDesc(ProductStatus.AVAILABLE);
    }

    public List<Product> discounted() {
        return productRepository.findDiscounted(PageRequest.of(0, 8));
    }

    public List<Product> nearby(String province) {
        if (province == null || province.isBlank()) {
            return latest();
        }
        List<Product> list = productRepository
                .findTop8ByStatusAndProvinceOrderByCreatedAtDesc(ProductStatus.AVAILABLE, province);
        return list.isEmpty() ? latest() : list;
    }

    public List<Product> related(Product product) {
        List<Product> list = productRepository.findByCategoryIdAndStatusAndIdNot(
                product.getCategory().getId(), ProductStatus.AVAILABLE, product.getId());
        return list.size() > 8 ? list.subList(0, 8) : list;
    }

    public List<Product> findBySeller(Long sellerId) {
        return productRepository.findBySellerIdOrderByCreatedAtDesc(sellerId);
    }

    /** Đếm số sản phẩm của một người bán (dùng cho hồ sơ cá nhân). */
    public long countOfSeller(Long sellerId) {
        return productRepository.countBySellerId(sellerId);
    }

    /**
     * Tạo sản phẩm mới từ form.
     * Kiểm tra: giá > 0, giá gốc >= giá bán, danh mục tồn tại.
     */
    @Transactional
    public Product create(ProductForm form, User seller) {
        if (seller == null || !seller.isSeller()) {
            throw new ForbiddenException("Tài khoản chưa được cấp quyền người bán. Vui lòng đăng ký và chờ admin phê duyệt.");
        }
        validateForm(form);

        Product p = new Product();
        applyForm(p, form);
        p.setSeller(seller);
        p.setStatus(seller.isAdmin() ? ProductStatus.AVAILABLE : ProductStatus.PENDING);
        p.setViewCount(0);

        // Ảnh: mỗi dòng là một URL
        List<String> urls = parseImageUrls(form.getImageUrls());
        if (urls.isEmpty()) {
            urls = List.of("/images/no-image.svg");
        }
        for (int i = 0; i < urls.size(); i++) {
            p.getImages().add(new ProductImage(p, urls.get(i), i));
        }
        Product saved = productRepository.save(p);
        // Gửi email xác nhận đăng sản phẩm cho người bán
        emailService.sendProductPosted(saved);
        return saved;
    }

    /** Sửa sản phẩm - chỉ chủ sở hữu hoặc admin. */
    @Transactional
    public Product update(Long id, ProductForm form, User actor) {
        if (actor == null || !actor.isSeller()) {
            throw new ForbiddenException("Tài khoản chưa được cấp quyền người bán.");
        }
        Product p = findById(id);
        if (!p.getSeller().getId().equals(actor.getId()) && !actor.isAdmin()) {
            throw new ForbiddenException("Bạn không có quyền sửa sản phẩm của người khác");
        }
        validateForm(form);
        applyForm(p, form);

        // ------------------------------------------------------------------
        // SỬA LỖI: "đăng bán xong sản phẩm không hiện ra"
        //
        // Khi sản phẩm bán hết, OrderService đặt status = SOLD. Sau đó người bán
        // vào sửa và nhập lại số lượng (nhập thêm hàng) — nhưng status vẫn là SOLD.
        // Mọi truy vấn hiển thị (trang chủ, sàn trao đổi, sản phẩm liên quan) đều
        // lọc status = AVAILABLE, nên sản phẩm "biến mất" dù đã có hàng trở lại.
        //
        // Quy tắc: nếu đang SOLD mà số lượng mới > 0 thì đưa về AVAILABLE.
        // Không đụng tới HIDDEN (admin ẩn) và EXCHANGING (đang trao đổi).
        // ------------------------------------------------------------------
        if (p.getStatus() == ProductStatus.SOLD
                && p.getQuantity() != null && p.getQuantity() > 0) {
            p.setStatus(ProductStatus.AVAILABLE);
        }

        // Cập nhật ảnh: xóa hết rồi thêm lại theo danh sách mới
        List<String> urls = parseImageUrls(form.getImageUrls());
        if (form.getImageUrls() != null) {
            p.getImages().clear();
            for (int i = 0; i < urls.size(); i++) {
                p.getImages().add(new ProductImage(p, urls.get(i), i));
            }
        }
        return productRepository.save(p);
    }

    /** Gỡ khỏi sàn, giữ nguyên sản phẩm nếu có giao dịch hoặc hỗ trợ liên quan. */
    @Transactional
    public boolean delete(Long id, User actor) {
        if (actor == null || !actor.isSeller()) {
            throw new ForbiddenException("Tài khoản chưa được cấp quyền người bán.");
        }
        Product p = findById(id);
        if (!p.getSeller().getId().equals(actor.getId()) && !actor.isAdmin()) {
            throw new ForbiddenException("Bạn không có quyền xóa sản phẩm của người khác");
        }
        if (orderDetailRepository.existsByProductId(id)
                || exchangeItemRepository.existsByProductId(id)
                || !exchangeRequestRepository.findAllReferencingProduct(id).isEmpty()
                || supportTicketRepository.existsByProductId(id)
                || productVariantRepository.existsByProductIdOrItemId(id, id)) {
            p.setStatus(ProductStatus.HIDDEN);
            p.setFeatured(false);
            return false;
        }
        reviewRepository.deleteByProductId(id);
        favoriteRepository.deleteByProductId(id);
        conversationRepository.detachProduct(id);

        productRepository.delete(p);
        return true;
    }

    /** Đổi trạng thái: còn hàng / đã bán / đang trao đổi. */
    @Transactional
    public void changeStatus(Long id, ProductStatus status, User actor) {
        if (actor == null || !actor.isSeller()) {
            throw new ForbiddenException("Tài khoản chưa được cấp quyền người bán.");
        }
        Product p = findById(id);
        if (!p.getSeller().getId().equals(actor.getId()) && !actor.isAdmin()) {
            throw new ForbiddenException("Bạn không có quyền đổi trạng thái sản phẩm này");
        }
        if (!actor.isAdmin() && (!p.getStatus().isPublic() || (!status.isPublic() && status != ProductStatus.HIDDEN))) {
            throw new ForbiddenException("Chỉ Admin được thay đổi trạng thái kiểm duyệt.");
        }
        p.setStatus(status);
        productRepository.save(p);
    }

    /** Admin duyệt / ẩn sản phẩm vi phạm. */
    @Transactional
    public Product toggleHidden(Long id) {
        Product p = findById(id);
        p.setStatus(p.getStatus() == ProductStatus.HIDDEN ? ProductStatus.AVAILABLE : ProductStatus.HIDDEN);
        return productRepository.save(p);
    }

    @Transactional
    public Product toggleFeatured(Long id) {
        Product p = findById(id);
        p.setFeatured(!p.isFeatured());
        return productRepository.save(p);
    }

    public Page<Product> adminSearch(String kw, Long categoryId, ProductStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), size);
        return productRepository.adminSearch(
                (kw == null || kw.isBlank()) ? null : kw.trim(),
                categoryId,
                status,
                pageable);
    }

    @Transactional
    public Product adminUpdateStock(Long id, int quantity) {
        if (quantity < 0 || quantity > 99999) {
            throw new BusinessException("Số lượng tồn kho phải từ 0 đến 99.999");
        }
        Product p = findById(id);
        p.setQuantity(quantity);
        if (quantity == 0 && p.getStatus() == ProductStatus.AVAILABLE) {
            p.setStatus(ProductStatus.SOLD);
        } else if (quantity > 0 && p.getStatus() == ProductStatus.SOLD) {
            p.setStatus(ProductStatus.AVAILABLE);
        }
        return productRepository.save(p);
    }

    /** Điểm đánh giá trung bình của sản phẩm. */
    public double ratingOf(Long productId) {
        Double avg = reviewRepository.avgRatingOfProduct(productId);
        return avg == null ? 0 : Math.round(avg * 10) / 10.0;
    }

    public long reviewCountOf(Long productId) {
        return reviewRepository.countByProductId(productId);
    }

    // ---------- Hàm phụ trợ ----------

    /**
     * Kiểm tra dữ liệu form ở tầng nghiệp vụ (bổ sung cho @Valid ở DTO).
     *
     * SỬA LỖI: trước đây dùng thẳng ProductCondition.valueOf(form.getCondition())
     * nên khi client gửi giá trị lạ (ví dụ "RAC") sẽ ném
     * IllegalArgumentException với thông báo nội bộ
     * "No enum constant com.vietmarket.entity.ProductCondition.RAC"
     * và thông báo đó bị in thẳng ra giao diện -> lộ cấu trúc code.
     * Giờ kiểm tra trước và báo lỗi thân thiện bằng tiếng Việt.
     */
    private void validateForm(ProductForm form) {
        if (form.getPrice() == null || form.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Giá bán phải lớn hơn 0");
        }
        if (form.getOriginalPrice() != null
                && form.getOriginalPrice().compareTo(BigDecimal.ZERO) > 0
                && form.getOriginalPrice().compareTo(form.getPrice()) < 0) {
            throw new BusinessException("Giá gốc không được nhỏ hơn giá bán");
        }
        if (form.getQuantity() == null || form.getQuantity() < 1) {
            throw new BusinessException("Số lượng phải ít nhất là 1");
        }
        if (form.getQuantity() > 10000) {
            throw new BusinessException("Số lượng tối đa là 10.000");
        }
        if (parseCondition(form.getCondition()) == null) {
            throw new BusinessException("Tình trạng sản phẩm không hợp lệ");
        }
        if (parseTradeType(form.getTradeType()) == null) {
            throw new BusinessException("Hình thức giao dịch không hợp lệ");
        }
        if (form.getProvince() == null || form.getProvince().isBlank()) {
            throw new BusinessException("Vui lòng chọn tỉnh/thành phố");
        }
        Provinces.requireWard(form.getProvince().trim(), form.getWard());
        if (form.getCategoryId() == null
                || !categoryRepository.existsById(form.getCategoryId())) {
            throw new BusinessException("Danh mục không tồn tại");
        }
    }

    /** Chuyển chuỗi tình trạng sang enum, trả null nếu không hợp lệ (không ném lỗi). */
    private ProductCondition parseCondition(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return ProductCondition.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    /** Chuyển chuỗi hình thức giao dịch sang enum, trả null nếu không hợp lệ. */
    private TradeType parseTradeType(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return TradeType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private void applyForm(Product p, ProductForm form) {
        p.setName(form.getName().trim());
        p.setDescription(form.getDescription().trim());
        p.setPrice(form.getPrice());
        p.setOriginalPrice(form.getOriginalPrice());
        p.setQuantity(form.getQuantity());
        p.setProvince(form.getProvince().trim());
        p.setWard(form.getWard() == null ? null : form.getWard().trim());
        p.setCondition(parseCondition(form.getCondition()));
        p.setTradeType(parseTradeType(form.getTradeType()));
        p.setCategory(categoryRepository.findById(form.getCategoryId())
                .orElseThrow(() -> new BusinessException("Danh mục không tồn tại")));
    }

    /** Tách chuỗi nhiều dòng thành danh sách URL, bỏ dòng trống và trùng. */
    private List<String> parseImageUrls(String raw) {
        List<String> result = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return result;
        }
        for (String line : raw.split("\\r?\\n")) {
            String url = line.trim();
            if (!url.isEmpty() && !result.contains(url)) {
                result.add(url);
            }
        }
        return result;
    }
}
