package com.vietmarket.controller;

import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.repository.*;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final ProductService productService;
    private final CategoryService categoryService;
    private final OrderService orderService;
    private final SellerApplicationService sellerApplicationService;
    private final AdminAuditService adminAuditService;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final ExchangeRequestRepository exchangeRepository;
    private final ComplaintRepository complaintRepository;
    private final ReviewRepository reviewRepository;
    private final CategoryRepository categoryRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationService notifications;
    private final FavoriteRepository favoriteRepository;
    private final AddressRepository addressRepository;
    private final AdminAuditLogRepository adminAuditLogRepository;
    private final CurrentUser currentUser;
    private final com.vietmarket.service.AccountReviewService accountReviewService;
    private final com.vietmarket.service.CustomerCareService customerCareService;

    @PostMapping("/users/{id}/ban")
    public String ban(@PathVariable Long id, @RequestParam boolean banned, @RequestParam String reason,
                      RedirectAttributes redirect) {
        try {
            accountReviewService.setBanned(currentUser.require(), id, banned, reason.strip());
            redirect.addFlashAttribute("successMessage", "Đã cập nhật trạng thái cấm tài khoản.");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users/" + id;
    }

    /** Dashboard tổng quan. */
    @GetMapping
    public String dashboard(@RequestParam(defaultValue = "day") String period, Model model) {
        model.addAttribute("userCount", userRepository.count());
        model.addAttribute("rejectedAccounts", userRepository.countByAccountStatus(AccountStatus.REJECTED));
        model.addAttribute("bannedAccounts", userRepository.countByAccountStatus(AccountStatus.BANNED));
        model.addAttribute("supportCount", userRepository.countByRoleName("CUSTOMER_SERVICE"));
        model.addAttribute("lockedCount", userRepository.countByEnabledFalse());
        model.addAttribute("activeAccounts", userRepository.countByAccountStatusAndEnabledTrue(AccountStatus.APPROVED));
        model.addAttribute("pendingProductCount", productRepository.countByStatus(ProductStatus.PENDING));
        model.addAttribute("activeProductCount", productRepository.countByStatus(ProductStatus.AVAILABLE));
        model.addAttribute("sellerCount", userRepository.countByRoleNameAndSellingApprovedTrue("CUSTOMER"));
        model.addAttribute("categoryCount", categoryRepository.count());
        model.addAttribute("productCount", productRepository.count());
        model.addAttribute("orderCount", orderRepository.count());
        model.addAttribute("complaintCount", complaintRepository.count());
        model.addAttribute("exchangeCount", exchangeRepository.count());
        model.addAttribute("conversationCount", conversationRepository.count());
        model.addAttribute("messageCount", messageRepository.count());
        model.addAttribute("reviewCount", reviewRepository.count());
        model.addAttribute("notificationCount", notificationRepository.count());
        model.addAttribute("favoriteCount", favoriteRepository.count());
        model.addAttribute("addressCount", addressRepository.count());
        model.addAttribute("revenue", orderService.totalRevenue());
        model.addAttribute("hiddenProducts", productRepository.countByStatus(ProductStatus.HIDDEN));
        model.addAttribute("pendingAppsCount", sellerApplicationService.countByStatus(SellerApplicationStatus.PENDING));
        model.addAttribute("approvedAppsCount", sellerApplicationService.countByStatus(SellerApplicationStatus.APPROVED));
        model.addAttribute("rejectedAppsCount", sellerApplicationService.countByStatus(SellerApplicationStatus.REJECTED));
        model.addAttribute("recentSellerApps", sellerApplicationService.adminSearch(null, null, PageRequest.of(0, 5)).getContent());
        model.addAttribute("recentAuditLogs", adminAuditLogRepository.findTop10ByOrderByCreatedAtDesc());

        var unit = switch (period) {
            case "week" -> java.time.temporal.ChronoUnit.WEEKS;
            case "month" -> java.time.temporal.ChronoUnit.MONTHS;
            case "year" -> java.time.temporal.ChronoUnit.YEARS;
            default -> java.time.temporal.ChronoUnit.DAYS;
        };
        java.time.LocalDate today = java.time.LocalDate.now();
        var lastStart = switch (unit) {
            case WEEKS -> today.with(java.time.DayOfWeek.MONDAY);
            case MONTHS -> today.withDayOfMonth(1);
            case YEARS -> today.withDayOfYear(1);
            default -> today;
        };
        int buckets = switch (unit) {
            case WEEKS, DAYS -> 7;
            case MONTHS -> 12;
            default -> 5;
        };
        var labels = new ArrayList<String>();
        var totals = new ArrayList<BigDecimal>();
        for (int offset = buckets - 1; offset >= 0; offset--) {
            var start = lastStart.minus(offset, unit);
            var end = start.plus(1, unit);
            String label = switch (unit) {
                case MONTHS -> start.getMonthValue() + "/" + start.getYear();
                case YEARS -> String.valueOf(start.getYear());
                default -> start.getDayOfMonth() + "/" + start.getMonthValue();
            };
            labels.add(label);
            totals.add(orderRepository.revenueInPeriod(start.atStartOfDay(), end.atStartOfDay()));
        }
        var maxRevenue = totals.stream().max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        List<Map<String, Object>> revenueChart = new ArrayList<>();
        for (int index = 0; index < buckets; index++) {
            BigDecimal amount = totals.get(index);
            int percent = amount.signum() == 0 ? 0 : Math.max(4,
                    amount.multiply(BigDecimal.valueOf(100)).divide(maxRevenue, 0, java.math.RoundingMode.HALF_UP).intValue());
            revenueChart.add(Map.of("label", labels.get(index), "value", amount, "percent", percent));
        }
        model.addAttribute("revenueChart", revenueChart);
        model.addAttribute("period", switch (unit) {
            case WEEKS -> "week";
            case MONTHS -> "month";
            case YEARS -> "year";
            default -> "day";
        });
        model.addAttribute("recentOrders", orderRepository.findTop8ByOrderByCreatedAtDesc());

        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (Object[] row : productRepository.countGroupByCategory()) {
            byCategory.put((String) row[0], ((Number) row[1]).longValue());
        }
        model.addAttribute("byCategory", byCategory);
        Map<OrderStatus, Long> orderStatusCounts = new LinkedHashMap<>();
        for (OrderStatus status : OrderStatus.values()) {
            orderStatusCounts.put(status, orderRepository.countByStatus(status));
        }
        model.addAttribute("orderStatusCounts", orderStatusCounts);
        model.addAttribute("completedOrderCount", orderStatusCounts.get(OrderStatus.COMPLETED));
        model.addAttribute("cancelledOrderCount", orderStatusCounts.get(OrderStatus.CANCELLED));
        return "admin/dashboard";
    }

    /** Quản lý tài khoản: tìm kiếm, lọc theo vai trò/trạng thái, khóa/mở khóa. */
    @GetMapping("/users")
    public String users(@RequestParam(required = false) String q,
                        @RequestParam(required = false) String role,
                        @RequestParam(required = false) Boolean enabled,
                        @RequestParam(required = false) AccountStatus accountStatus,
                        @RequestParam(defaultValue = "0") int page,
                        Model model) {
        var result = userRepository.adminSearchWithStatus(
                blankToNull(q),
                blankToNull(role),
                enabled, accountStatus,
                PageRequest.of(Math.max(page, 0), 15));
        model.addAttribute("page", result);
        model.addAttribute("users", result.getContent());
        model.addAttribute("q", q == null ? "" : q.trim());
        model.addAttribute("selectedRole", role == null ? "" : role.trim());
        model.addAttribute("selectedEnabled", enabled);
        model.addAttribute("selectedAccountStatus", accountStatus);
        model.addAttribute("accountStatuses", AccountStatus.values());
        return "admin/users";
    }

    /** Chi tiết tài khoản & thông tin gian hàng / hoạt động. */
    @GetMapping("/users/{id}")
    public String userDetail(@PathVariable Long id, Model model) {
        User target = userService.findById(id);
        model.addAttribute("targetUser", target);
        model.addAttribute("careNotes", customerCareService.notes(id));
        var products = productRepository.findBySellerIdOrderByCreatedAtDesc(id);
        model.addAttribute("products", products);
        model.addAttribute("publishedCount", products.stream()
                .filter(product -> product.getStatus() == com.vietmarket.entity.ProductStatus.AVAILABLE).count());
        model.addAttribute("buyerOrdersCount", orderRepository.countByBuyerId(id));
        model.addAttribute("sellerOrdersCount", orderRepository.countBySellerId(id));
        model.addAttribute("favoriteCount", favoriteRepository.countByUserId(id));
        model.addAttribute("addresses", addressRepository.findByUserIdOrderByDefaultAddressDescIdDesc(id));
        model.addAttribute("latestApplication", sellerApplicationService.findLatestOfUser(id).orElse(null));
        return "admin/user-detail";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggleUser(@PathVariable Long id,
                             @RequestParam(required = false) String redirectTo,
                             RedirectAttributes ra) {
        try {
            User admin = currentUser.require();
            User updated = userService.toggleEnabled(id, admin.getId());
            String actionLabel = updated.isEnabled() ? "Mở khóa tài khoản " : "Khóa tài khoản ";
            adminAuditService.record(admin,
                    updated.isEnabled() ? "UNLOCK_USER" : "LOCK_USER",
                    "USER",
                    updated.getId(),
                    actionLabel + updated.getEmail());
            ra.addFlashAttribute("successMessage", actionLabel + updated.getEmail() + " thành công.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:" + safeRedirect(redirectTo, "/admin/users");
    }

    @PostMapping("/users/{id}/store")
    public String updateStoreInfo(@PathVariable Long id,
                                  @RequestParam String storeName,
                                  @RequestParam(required = false) String businessAddress,
                                  RedirectAttributes ra) {
        try {
            User admin = currentUser.require();
            User updated = userService.adminUpdateStoreDetails(id, storeName, businessAddress);
            adminAuditService.record(admin, "UPDATE_STORE", "USER", updated.getId(),
                    "Cập nhật gian hàng \"" + updated.getStoreName() + "\" của " + updated.getEmail());
            ra.addFlashAttribute("successMessage", "Đã cập nhật thông tin gian hàng.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users/" + id;
    }

    /** Admin cấp quyền nhân viên chăm sóc khách hàng. */
    @PostMapping("/users/{id}/grant-cs")
    public String grantCs(@PathVariable Long id, RedirectAttributes ra) {
        try {
            User admin = currentUser.require();
            User updated = userService.grantCustomerServiceRole(id, admin.getId());
            adminAuditService.record(admin, "GRANT_CS", "USER", updated.getId(),
                    "Cấp quyền CUSTOMER_SERVICE cho " + updated.getEmail());
            ra.addFlashAttribute("successMessage",
                    "Đã cấp quyền nhân viên chăm sóc khách hàng cho " + updated.getEmail() + ".");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users/" + id;
    }

    /** Admin thu hồi quyền nhân viên chăm sóc khách hàng. */
    @PostMapping("/users/{id}/revoke-cs")
    public String revokeCs(@PathVariable Long id, RedirectAttributes ra) {
        try {
            User admin = currentUser.require();
            User updated = userService.revokeCustomerServiceRole(id, admin.getId());
            adminAuditService.record(admin, "REVOKE_CS", "USER", updated.getId(),
                    "Thu hồi quyền CUSTOMER_SERVICE của " + updated.getEmail());
            ra.addFlashAttribute("successMessage",
                    "Đã thu hồi quyền CSKH, hạ " + updated.getEmail() + " về Người dùng.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users/" + id;
    }

    @GetMapping("/stores")
    public String stores(@RequestParam(required = false) String q,
                         @RequestParam(defaultValue = "0") int page,
                         Model model) {
        var result = userRepository.adminSearchApprovedStores(
                blankToNull(q),
                PageRequest.of(Math.max(page, 0), 15));
        Map<Long, Long> productCounts = new LinkedHashMap<>();
        Map<Long, Long> orderCounts = new LinkedHashMap<>();
        for (User s : result.getContent()) {
            productCounts.put(s.getId(), productRepository.countBySellerId(s.getId()));
            orderCounts.put(s.getId(), orderRepository.countBySellerId(s.getId()));
        }
        model.addAttribute("page", result);
        model.addAttribute("stores", result.getContent());
        model.addAttribute("productCounts", productCounts);
        model.addAttribute("orderCounts", orderCounts);
        model.addAttribute("q", q == null ? "" : q.trim());
        return "admin/stores";
    }

    /** Quản lý sản phẩm toàn sàn (gồm cả HIDDEN & SOLD). */
    @GetMapping("/products")
    public String products(@RequestParam(required = false) String q,
                           @RequestParam(required = false) Long categoryId,
                           @RequestParam(required = false) String status,
                           @RequestParam(defaultValue = "0") int page,
                           Model model) {
        ProductStatus parsedStatus = parseEnum(status, ProductStatus.class);
        var result = productService.adminSearch(q, categoryId, parsedStatus, page, 15);
        model.addAttribute("page", result);
        model.addAttribute("products", result.getContent());
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("statuses", ProductStatus.values());
        model.addAttribute("q", q == null ? "" : q.trim());
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("selectedStatus", parsedStatus != null ? parsedStatus.name() : "");
        return "admin/products";
    }

    @GetMapping("/products/{id}")
    public String productDetail(@PathVariable Long id, Model model) {
        Product p = productService.findById(id);
        model.addAttribute("product", p);
        model.addAttribute("selectedStatus", p.getStatus().name());
        model.addAttribute("reviews", reviewRepository.findByProductIdOrderByCreatedAtDesc(id));
        return "admin/product-detail";
    }

    @PostMapping("/products/{id}/review")
    @org.springframework.transaction.annotation.Transactional
    public String reviewProduct(@PathVariable Long id, @RequestParam boolean approve,
                                @RequestParam(defaultValue = "") String reason, RedirectAttributes redirect) {
        Product product = productService.findById(id);
        if (product.getStatus() != ProductStatus.PENDING) {
            redirect.addFlashAttribute("errorMessage", "Sản phẩm không còn chờ duyệt.");
        } else if (!approve && (reason.isBlank() || reason.strip().length() > 450)) {
            redirect.addFlashAttribute("errorMessage", "Nhập lý do từ chối từ 1 đến 450 ký tự.");
        } else {
            User admin = currentUser.require();
            product.setStatus(approve ? (product.getQuantity() > 0 ? ProductStatus.AVAILABLE : ProductStatus.SOLD)
                    : ProductStatus.REJECTED);
            product.setModerationReason(approve ? null : reason.strip());
            adminAuditService.record(admin, approve ? "APPROVE_PRODUCT" : "REJECT_PRODUCT", "PRODUCT", id,
                    approve ? "Duyệt sản phẩm" : reason.strip());
            notifications.push(product.getSeller(),
                    approve ? "Sản phẩm đã được duyệt" : "Sản phẩm bị từ chối",
                    approve ? product.getName() : reason.strip(),
                    "/seller/products");
            redirect.addFlashAttribute("successMessage", "Đã lưu kết quả kiểm duyệt.");
        }
        return "redirect:/admin/products/" + id;
    }

    @PostMapping("/products/{id}/stock")
    public String updateProductStock(@PathVariable Long id,
                                     @RequestParam int quantity,
                                     RedirectAttributes ra) {
        try {
            Product updated = productService.adminUpdateStock(id, quantity);
            adminAuditService.record(currentUser.require(), "UPDATE_PRODUCT_STOCK", "PRODUCT", updated.getId(),
                    "Cập nhật tồn kho \"" + updated.getName() + "\" thành " + quantity);
            ra.addFlashAttribute("successMessage", "Đã cập nhật số lượng tồn kho.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/products/" + id;
    }

    @PostMapping("/products/{id}/toggle-hidden")
    public String toggleHidden(@PathVariable Long id,
                               @RequestParam(required = false) String redirectTo,
                               RedirectAttributes ra) {
        Product existing = productService.findById(id);
        if (existing.getStatus() == ProductStatus.PENDING || existing.getStatus() == ProductStatus.REJECTED) {
            ra.addFlashAttribute("errorMessage", "Hãy dùng thao tác xét duyệt sản phẩm.");
            return "redirect:/admin/products/" + id;
        }
        Product p = productService.toggleHidden(id);
        adminAuditService.record(currentUser.require(), "TOGGLE_PRODUCT_VISIBILITY", "PRODUCT", p.getId(),
                "Đổi trạng thái \"" + p.getName() + "\" sang " + p.getStatus().getLabel());
        ra.addFlashAttribute("successMessage", "Đã đổi trạng thái hiển thị sản phẩm.");
        return "redirect:" + safeRedirect(redirectTo, "/admin/products");
    }

    @PostMapping("/products/{id}/toggle")
    public String toggleHiddenAlias(@PathVariable Long id,
                                    @RequestParam(required = false) String redirectTo,
                                    RedirectAttributes ra) {
        return toggleHidden(id, redirectTo, ra);
    }

    @PostMapping("/products/{id}/delete")
    public String deleteProduct(@PathVariable Long id, RedirectAttributes ra) {
        try {
            Product target = productService.findById(id);
            String productName = target.getName();
            boolean deleted = productService.delete(id, currentUser.require());
            adminAuditService.record(currentUser.require(), deleted ? "DELETE_PRODUCT" : "HIDE_PRODUCT", "PRODUCT", id,
                    (deleted ? "Xóa sản phẩm #" : "Ẩn sản phẩm #") + id + " \"" + productName + "\"");
            ra.addFlashAttribute("successMessage", deleted ? "Đã xóa sản phẩm."
                    : "Đã ẩn sản phẩm để giữ dữ liệu giao dịch hoặc hỗ trợ liên quan.");
        } catch (BusinessException | ForbiddenException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", "Không xóa được sản phẩm: " + ex.getMessage());
        }
        return "redirect:/admin/products";
    }

    @PostMapping("/products/{id}/toggle-featured")
    public String toggleFeatured(@PathVariable Long id,
                                 @RequestParam(required = false) String redirectTo,
                                 RedirectAttributes ra) {
        Product p = productService.toggleFeatured(id);
        adminAuditService.record(currentUser.require(), "TOGGLE_PRODUCT_FEATURED", "PRODUCT", p.getId(),
                (p.isFeatured() ? "Bật nổi bật " : "Tắt nổi bật ") + "\"" + p.getName() + "\"");
        ra.addFlashAttribute("successMessage", "Đã đổi trạng thái nổi bật.");
        return "redirect:" + safeRedirect(redirectTo, "/admin/products");
    }

    /** Quản lý danh mục. */
    @GetMapping("/categories")
    public String categories(Model model) {
        List<Category> categories = categoryService.findAll();
        Map<Long, Long> counts = new LinkedHashMap<>();
        for (Category c : categories) {
            counts.put(c.getId(), productRepository.countByCategoryId(c.getId()));
        }
        model.addAttribute("categories", categories);
        model.addAttribute("productCounts", counts);
        return "admin/categories";
    }

    @PostMapping("/categories")
    public String createCategory(@RequestParam String name,
                                 @RequestParam(required = false) String icon,
                                 RedirectAttributes ra) {
        try {
            Category c = categoryService.create(name, icon);
            adminAuditService.record(currentUser.require(), "CREATE_CATEGORY", "CATEGORY", c.getId(),
                    "Tạo danh mục \"" + c.getName() + "\"");
            ra.addFlashAttribute("successMessage", "Đã thêm danh mục mới.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/categories";
    }

    @PostMapping("/categories/{id}")
    public String updateCategory(@PathVariable Long id,
                                 @RequestParam String name,
                                 @RequestParam(required = false) String icon,
                                 RedirectAttributes ra) {
        try {
            Category c = categoryService.update(id, name, icon);
            adminAuditService.record(currentUser.require(), "UPDATE_CATEGORY", "CATEGORY", c.getId(),
                    "Cập nhật danh mục #" + c.getId() + " -> \"" + c.getName() + "\"");
            ra.addFlashAttribute("successMessage", "Đã cập nhật danh mục.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/categories";
    }

    @PostMapping("/categories/{id}/delete")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes ra) {
        try {
            Category target = categoryService.findById(id);
            String name = target.getName();
            categoryService.delete(id);
            adminAuditService.record(currentUser.require(), "DELETE_CATEGORY", "CATEGORY", id,
                    "Xóa danh mục #" + id + " \"" + name + "\"");
            ra.addFlashAttribute("successMessage", "Đã xóa danh mục.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/categories";
    }

    @GetMapping("/stats")
    public String previousStats() {
        return "redirect:/admin#thong-ke";
    }

    // ==================== HỒ SƠ ĐĂNG KÝ NGƯỜI BÁN ====================

    @GetMapping("/seller-applications")
    public String sellerApplications(@RequestParam(required = false) String kw,
                                     @RequestParam(required = false) String status,
                                     @RequestParam(defaultValue = "0") int page,
                                     Model model) {
        SellerApplicationStatus parsedStatus = parseEnum(status, SellerApplicationStatus.class);
        var apps = sellerApplicationService.adminSearch(kw, parsedStatus, PageRequest.of(Math.max(0, page), 12));
        model.addAttribute("applications", apps);
        model.addAttribute("kw", kw == null ? "" : kw.trim());
        model.addAttribute("selectedStatus", parsedStatus != null ? parsedStatus.name() : "");
        model.addAttribute("statuses", SellerApplicationStatus.values());
        model.addAttribute("pendingCount", sellerApplicationService.countByStatus(SellerApplicationStatus.PENDING));
        model.addAttribute("approvedCount", sellerApplicationService.countByStatus(SellerApplicationStatus.APPROVED));
        model.addAttribute("rejectedCount", sellerApplicationService.countByStatus(SellerApplicationStatus.REJECTED));
        return "admin/seller-applications";
    }

    @GetMapping("/seller-applications/{id}")
    public String sellerApplicationDetail(@PathVariable Long id, Model model) {
        User admin = currentUser.require();
        SellerApplication app = sellerApplicationService.getForOwnerOrAdmin(id, admin);
        model.addAttribute("app", app);
        model.addAttribute("selectedStatus", app.getStatus().name());
        model.addAttribute("histories", sellerApplicationService.getHistories(id));
        return "admin/seller-application-detail";
    }

    @PostMapping("/seller-applications/{id}/approve")
    public String approveSellerApplication(@PathVariable Long id, RedirectAttributes ra) {
        try {
            SellerApplication app = sellerApplicationService.approve(id, currentUser.require());
            ra.addFlashAttribute("successMessage",
                    "Đã duyệt hồ sơ gian hàng \"" + app.getStoreName() + "\" và cấp quyền Người bán thành công.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/seller-applications/" + id;
    }

    @PostMapping("/seller-applications/{id}/reject")
    public String rejectSellerApplication(@PathVariable Long id,
                                          @RequestParam(required = false) String reason,
                                          RedirectAttributes ra) {
        try {
            SellerApplication app = sellerApplicationService.reject(id, currentUser.require(), reason);
            ra.addFlashAttribute("successMessage",
                    "Đã từ chối hồ sơ gian hàng \"" + app.getStoreName() + "\".");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/seller-applications/" + id;
    }

    private String blankToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }

    private String safeRedirect(String redirectTo, String fallback) {
        if (redirectTo != null && redirectTo.startsWith("/admin")) {
            return redirectTo;
        }
        return fallback;
    }

    private <E extends Enum<E>> E parseEnum(String raw, Class<E> enumClass) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(enumClass, raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
