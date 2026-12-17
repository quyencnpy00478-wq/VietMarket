package com.vietmarket.controller;

import com.vietmarket.dto.ProductForm;
import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.*;
import com.vietmarket.util.Provinces;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Sản phẩm: danh sách + tìm kiếm/lọc, chi tiết, đăng bán, sửa, xóa.
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class ProductController {

    private final ProductService productService;
    private final ProductCatalogService catalogService;
    private final CategoryService categoryService;
    private final FavoriteService favoriteService;
    private final ReviewService reviewService;
    private final MessageService messageService;
    private final NotificationService notificationService;
    private final CurrentUser currentUser;
    private final ProductGallery productGallery;

    /**
     * Danh sách sản phẩm có tìm kiếm, lọc, sắp xếp, phân trang.
     * Mọi tham số đều tùy chọn; bỏ trống = không lọc.
     */
    @GetMapping("/products")
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) Long category,
                       @RequestParam(required = false) String province,
                       @RequestParam(required = false) BigDecimal minPrice,
                       @RequestParam(required = false) BigDecimal maxPrice,
                       @RequestParam(required = false) String condition,
                       @RequestParam(required = false) String tradeType,
                       @RequestParam(required = false) String status,
                       @RequestParam(defaultValue = "newest") String sort,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {

        ProductCondition cond = parseEnum(ProductCondition.class, condition);
        TradeType trade = parseEnum(TradeType.class, tradeType);
        ProductStatus st = parseEnum(ProductStatus.class, status);

        if (page > 100_000) page = 0;
        Page<Product> result = productService.search(q, category, province, minPrice, maxPrice,
                cond, trade, st, sort, page, 6);
        if (result.getTotalPages() > 0 && result.getNumber() >= result.getTotalPages()) {
            result = productService.search(q, category, province, minPrice, maxPrice,
                    cond, trade, st, sort, result.getTotalPages() - 1, 6);
        }

        model.addAttribute("page", result);
        model.addAttribute("products", result.getContent());
        model.addAttribute("catalogStats", catalogService.statsFor(result.getContent()));
        model.addAttribute("categories", categoryService.findAllActive());
        model.addAttribute("provinces", Provinces.ALL);
        model.addAttribute("conditions", ProductCondition.values());
        model.addAttribute("tradeTypes", TradeType.values());
        model.addAttribute("statuses", ProductStatus.values());

        // Giữ lại giá trị đã lọc để hiển thị lại trên form
        model.addAttribute("q", q);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("selectedProvince", province);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("selectedCondition", condition);
        model.addAttribute("selectedTradeType", tradeType);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("sort", sort);

        addHeaderBadges(model);
        return "product/list";
    }

    /** Chi tiết sản phẩm: gallery, thông số, đánh giá, sản phẩm liên quan. */
    @GetMapping("/product/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Product p = productService.findById(id);

        // Sản phẩm bị admin ẩn (HIDDEN) chỉ chủ sở hữu hoặc admin mới xem được.
        // Khách truy cập thẳng URL sẽ nhận 404 thay vì xem được nội dung vi phạm.
        var viewer = currentUser.get();
        if (!p.getStatus().isPublic()
                && (viewer == null || (!p.getSeller().getId().equals(viewer.getId()) && !viewer.isAdmin()))) {
            throw new com.vietmarket.exception.NotFoundException(
                    "Sản phẩm không tồn tại hoặc đã bị ẩn bởi quản trị viên");
        }

        productService.increaseView(id);

        model.addAttribute("product", p);
        List<Product> related = productService.related(p);
        List<Product> productsOnPage = new ArrayList<>(related);
        productsOnPage.add(p);
        var stats = catalogService.statsFor(productsOnPage);
        var productStats = stats.get(id);
        var variants = catalogService.variantsFor(id);
        var information = catalogService.informationFor(id);

        model.addAttribute("related", related);
        model.addAttribute("catalogStats", stats);
        model.addAttribute("soldUnits", productStats.sold());
        model.addAttribute("information", information);
        model.addAttribute("introduction", catalogService.introductionFor(p));
        model.addAttribute("variants", variants);
        model.addAttribute("maxPurchaseQuantity", variants.isEmpty()
                ? Math.min(p.getQuantity(), CartService.MAX_QTY_PER_LINE)
                : variants.stream().map(ProductVariant::getItem).filter(Product::isAvailable)
                        .mapToInt(item -> Math.min(item.getQuantity(), CartService.MAX_QTY_PER_LINE))
                        .max().orElse(0));
        model.addAttribute("shippingFee", OrderService.SHIPPING_FEE);
        model.addAttribute("reviews", reviewService.ofProduct(id));
        model.addAttribute("rating", productStats.rating());
        model.addAttribute("reviewCount", productStats.reviews());
        model.addAttribute("sellerRating", reviewService.reputationOf(p.getSeller().getId()));
        model.addAttribute("sellerReviewCount", reviewService.countOf(p.getSeller().getId()));
        model.addAttribute("sellerProductCount", productService.findBySeller(p.getSeller().getId()).size());

        var user = viewer;
        if (user != null) {
            model.addAttribute("isFavorite", favoriteService.isFavorite(user.getId(), id));
            model.addAttribute("isOwner", p.getSeller().getId().equals(user.getId()));
            // Nếu người dùng đã mua sản phẩm trong một đơn đã hoàn tất và chưa đánh giá,
            // gợi ý họ tới trang đơn hàng để viết đánh giá.
            model.addAttribute("reviewableOrderId",
                    reviewService.findReviewableOrderId(user.getId(), id));
        }
        addHeaderBadges(model);
        return "product/detail";
    }

    /** Form đăng bán sản phẩm mới. */
    @GetMapping("/product/new")
    public String newForm(Model model) {
        User me = currentUser.require();
        if (!me.isSeller()) {
            throw new ForbiddenException("Bạn cần hoàn tất đăng ký và được duyệt quyền người bán trước khi đăng sản phẩm.");
        }
        if (!model.containsAttribute("productForm")) {
            model.addAttribute("productForm", new ProductForm());
        }
        model.addAttribute("editing", false);
        prepareFormModel(model);
        return "product/form";
    }

    /** Lưu sản phẩm mới. */
    @PostMapping("/product/new")
    public String create(@Valid @ModelAttribute("productForm") ProductForm form,
                         BindingResult binding,
                         @RequestParam(value = "imageFiles", required = false) List<MultipartFile> imageFiles,
                         @RequestParam(required = false) String imageOrder,
                         Model model,
                         RedirectAttributes ra) {
        User me = currentUser.require();
        if (!me.isSeller()) {
            throw new ForbiddenException("Bạn cần được duyệt quyền người bán trước khi đăng sản phẩm.");
        }
        model.addAttribute("editing", false);
        prepareFormModel(model);
        if (binding.hasErrors()) {
            addImageRetryHint(model, imageFiles);
            return "product/form";
        }
        List<String> uploaded = new ArrayList<>();
        String originalUrls = form.getImageUrls();
        try {
            form.setImageUrls(productGallery.save(originalUrls, imageFiles, imageOrder, uploaded));
            Product saved = productService.create(form, currentUser.require());
            // Không hứa "email đã gửi" vì EmailService im lặng bỏ qua khi chưa cấu hình Gmail.
            ra.addFlashAttribute("successMessage", me.isAdmin() ? "Sản phẩm đã được đăng." : "Đã gửi sản phẩm để Admin xét duyệt.");
            return "redirect:/product/" + saved.getId();
        } catch (BusinessException ex) {
            productGallery.discard(uploaded);
            form.setImageUrls(originalUrls);
            addImageRetryHint(model, imageFiles);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("editing", false);
            return "product/form";
        } catch (Exception ex) {
            productGallery.discard(uploaded);
            form.setImageUrls(originalUrls);
            addImageRetryHint(model, imageFiles);
            // Không in ex.getMessage() ra giao diện: thông báo của exception hệ thống
            // có thể chứa tên class, tên cột, câu SQL -> lộ cấu trúc dự án.
            log.error("Lỗi khi đăng bán sản phẩm", ex);
            model.addAttribute("errorMessage",
                    "Không lưu được sản phẩm. Vui lòng kiểm tra lại thông tin và thử lại.");
            model.addAttribute("editing", false);
            return "product/form";
        }
    }

    /** Form sửa sản phẩm. */
    @GetMapping("/product/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Product p = productService.findById(id);
        var user = currentUser.require();
        if (!p.getSeller().getId().equals(user.getId()) && !user.isAdmin()) {
            throw new ForbiddenException("Bạn không có quyền sửa sản phẩm này");
        }

        ProductForm form = new ProductForm();
        form.setId(p.getId());
        form.setName(p.getName());
        form.setDescription(p.getDescription());
        form.setPrice(p.getPrice());
        form.setOriginalPrice(p.getOriginalPrice());
        form.setQuantity(p.getQuantity());
        form.setCategoryId(p.getCategory().getId());
        form.setCondition(p.getCondition().name());
        form.setTradeType(p.getTradeType().name());
        form.setProvince(p.getProvince());
        form.setWard(p.getWard());
        form.setImageUrls(p.getImages().stream()
                .map(ProductImage::getUrl)
                .reduce((a, b) -> a + "\n" + b).orElse(""));

        model.addAttribute("productForm", form);
        model.addAttribute("editing", true);
        prepareFormModel(model);
        return "product/form";
    }

    /** Xác nhận xóa sản phẩm (trang hỏi lại trước khi xóa). */
    @GetMapping("/product/{id}/delete")
    public String deleteConfirm(@PathVariable Long id, Model model) {
        Product p = productService.findById(id);
        var user = currentUser.require();
        if (!p.getSeller().getId().equals(user.getId()) && !user.isAdmin()) {
            throw new ForbiddenException("Bạn không có quyền xóa sản phẩm này");
        }
        model.addAttribute("product", p);
        addHeaderBadges(model);
        return "product/delete";
    }

    /** Cập nhật sản phẩm. */
    @PostMapping("/product/{id}/edit")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("productForm") ProductForm form,
                         BindingResult binding,
                         @RequestParam(value = "imageFiles", required = false) List<MultipartFile> imageFiles,
                         @RequestParam(required = false) String imageOrder,
                         Model model,
                         RedirectAttributes ra) {
        var product = productService.findById(id);
        var actor = currentUser.require();
        if (!actor.isSeller() || (!product.getSeller().getId().equals(actor.getId()) && !actor.isAdmin())) {
            throw new ForbiddenException("Bạn không có quyền sửa sản phẩm này");
        }
        form.setId(id);
        model.addAttribute("editing", true);
        prepareFormModel(model);
        if (binding.hasErrors()) {
            addImageRetryHint(model, imageFiles);
            return "product/form";
        }
        List<String> uploaded = new ArrayList<>();
        String originalUrls = form.getImageUrls();
        try {
            form.setImageUrls(productGallery.save(originalUrls, imageFiles, imageOrder, uploaded));
            productService.update(id, form, actor);
            ra.addFlashAttribute("successMessage", "Cập nhật sản phẩm thành công!");
            return "redirect:/product/" + id;
        } catch (BusinessException | ForbiddenException ex) {
            productGallery.discard(uploaded);
            form.setImageUrls(originalUrls);
            addImageRetryHint(model, imageFiles);
            model.addAttribute("errorMessage", ex.getMessage());
            return "product/form";
        } catch (Exception ex) {
            productGallery.discard(uploaded);
            form.setImageUrls(originalUrls);
            addImageRetryHint(model, imageFiles);
            log.error("Lỗi khi cập nhật sản phẩm id={}", id, ex);
            model.addAttribute("errorMessage",
                    "Không cập nhật được sản phẩm. Vui lòng kiểm tra lại thông tin và thử lại.");
            return "product/form";
        }
    }

    /** Xóa sản phẩm. */
    @PostMapping("/product/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            boolean deleted = productService.delete(id, currentUser.require());
            ra.addFlashAttribute("successMessage", deleted ? "Đã xóa sản phẩm."
                    : "Đã ẩn sản phẩm để giữ dữ liệu giao dịch hoặc hỗ trợ liên quan.");
            return "redirect:/seller/products";
        } catch (BusinessException | ForbiddenException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/product/" + id;
        }
    }

    /** Đổi trạng thái sản phẩm (còn hàng / đã bán / đang trao đổi). */
    @PostMapping("/product/{id}/status")
    public String changeStatus(@PathVariable Long id,
                               @RequestParam String status,
                               RedirectAttributes ra) {
        try {
            productService.changeStatus(id, ProductStatus.valueOf(status), currentUser.require());
            ra.addFlashAttribute("successMessage", "Đã cập nhật trạng thái sản phẩm.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/seller/products";
    }

    /** Bật/tắt yêu thích (gọi bằng AJAX từ trang chi tiết). */
    @PostMapping("/product/{id}/favorite")
    @ResponseBody
    public java.util.Map<String, Object> toggleFavorite(@PathVariable Long id) {
        var user = currentUser.get();
        if (user == null) {
            return java.util.Map.of("ok", false, "message", "Bạn cần đăng nhập");
        }
        boolean added = favoriteService.toggle(user, id);
        return java.util.Map.of("ok", true, "favorite", added,
                "message", added ? "Đã thêm vào yêu thích" : "Đã bỏ khỏi yêu thích");
    }

    // ---------- Hàm phụ trợ ----------

    private void prepareFormModel(Model model) {
        model.addAttribute("categories", categoryService.findAllActive());
        model.addAttribute("provinces", Provinces.ALL);
        model.addAttribute("conditions", ProductCondition.values());
        model.addAttribute("tradeTypes", TradeType.values());
        addHeaderBadges(model);
    }

    private void addHeaderBadges(Model model) {
        var user = currentUser.get();
        if (user != null) {
            model.addAttribute("unreadMessages", messageService.unreadCount(user.getId()));
            model.addAttribute("unreadNotifications", notificationService.unreadCount(user.getId()));
        }
    }

    private void addImageRetryHint(Model model, List<MultipartFile> files) {
        if (files == null) return;
        var names = files.stream().filter(file -> !file.isEmpty()).map(MultipartFile::getOriginalFilename).toList();
        if (!names.isEmpty()) model.addAttribute("imageRetryHint", "Vui lòng chọn lại ảnh mới: " + String.join(", ", names));
    }

    /** Chuyển chuỗi thành enum, trả null nếu rỗng hoặc sai (không làm vỡ trang). */
    private <E extends Enum<E>> E parseEnum(Class<E> type, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
