package com.vietmarket.controller;

import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.*;
import com.vietmarket.util.Provinces;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

/**
 * Khu vực NGƯỜI BÁN: dashboard, quản lý sản phẩm, đơn hàng, đánh giá, cửa hàng.
 * Chỉ tài khoản có quyền SELLER hoặc ADMIN mới được truy cập.
 */
@Controller
@RequiredArgsConstructor
public class SellerController {

    private final ProductService productService;
    private final OrderService orderService;
    private final ReviewService reviewService;
    private final ExchangeService exchangeService;
    private final MessageService messageService;
    private final NotificationService notificationService;
    private final UserService userService;
    private final CurrentUser currentUser;

    private User requireSeller() {
        User me = currentUser.require();
        if (!me.isSeller()) {
            throw new ForbiddenException("Tài khoản chưa được cấp quyền người bán. Vui lòng hoàn tất đăng ký người bán và chờ xét duyệt.");
        }
        return me;
    }

    /** Dashboard người bán: thống kê + danh sách sản phẩm. */
    @GetMapping("/seller")
    public String dashboard(Model model) {
        User me = requireSeller();
        List<Product> myProducts = productService.findBySeller(me.getId());
        List<Order> myOrders = orderService.ofSeller(me.getId());

        BigDecimal revenue = myOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED)
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("me", me);
        model.addAttribute("products", myProducts);
        model.addAttribute("orders", myOrders);
        model.addAttribute("productCount", myProducts.size());
        model.addAttribute("orderCount", myOrders.size());
        model.addAttribute("revenue", revenue);
        model.addAttribute("rating", reviewService.reputationOf(me.getId()));
        model.addAttribute("reviewCount", reviewService.countOf(me.getId()));
        // Danh sách đơn đang chờ xử lý (dùng cho bảng trong dashboard)
        List<Order> pendingOrders = myOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.PENDING).toList();
        model.addAttribute("pendingOrders", pendingOrders);
        model.addAttribute("pendingCount", (long) pendingOrders.size());
        model.addAttribute("exchangeRequests", exchangeService.inboxOf(me.getId()));
        addBadges(model);
        return "seller/dashboard";
    }

    /** Quản lý sản phẩm của tôi. */
    @GetMapping("/seller/products")
    public String myProducts(Model model) {
        User me = requireSeller();
        model.addAttribute("products", productService.findBySeller(me.getId()));
        model.addAttribute("statuses", ProductStatus.values());
        addBadges(model);
        return "seller/products";
    }

    /** Quản lý đơn hàng của cửa hàng. */
    @GetMapping("/seller/orders")
    public String myOrders(Model model) {
        User me = requireSeller();
        model.addAttribute("orders", orderService.ofSeller(me.getId()));
        model.addAttribute("statuses", OrderStatus.values());
        addBadges(model);
        return "seller/orders";
    }

    /** Đánh giá khách hàng dành cho tôi. */
    @GetMapping("/seller/reviews")
    public String myReviews(Model model) {
        User me = requireSeller();
        model.addAttribute("reviews", reviewService.ofSeller(me.getId()));
        model.addAttribute("rating", reviewService.reputationOf(me.getId()));
        model.addAttribute("reviewCount", reviewService.countOf(me.getId()));
        addBadges(model);
        return "seller/reviews";
    }

    /** Yêu cầu trao đổi gửi đến tôi. */
    @GetMapping("/seller/exchanges")
    public String myExchanges(Model model) {
        User me = requireSeller();
        List<ExchangeRequest> received = exchangeService.inboxOf(me.getId());
        List<ExchangeRequest> sent = exchangeService.sentBy(me.getId());
        model.addAttribute("received", received);
        model.addAttribute("sent", sent);
        // Template duyệt biến "requests" - gộp cả hai chiều để người bán thấy tất cả
        List<ExchangeRequest> all = new java.util.ArrayList<>(received);
        all.addAll(sent);
        all.sort(java.util.Comparator.comparing(ExchangeRequest::getCreatedAt).reversed());
        model.addAttribute("requests", all);
        addBadges(model);
        return "seller/exchanges";
    }

    /** Sửa thông tin cửa hàng (dùng chung form hồ sơ). */
    @GetMapping("/seller/store")
    public String storeInfo(Model model) {
        User me = requireSeller();
        model.addAttribute("me", me);
        model.addAttribute("provinces", Provinces.ALL);
        addBadges(model);
        return "seller/store";
    }

    @PostMapping("/seller/store")
    public String updateStore(@RequestParam String fullName,
                              @RequestParam String phone,
                              @RequestParam(required = false) String province,
                              @RequestParam(required = false) String bio,
                              RedirectAttributes ra) {
        User me = requireSeller();
        try {
            userService.updateStore(me.getId(), fullName, phone, province, bio);
            ra.addFlashAttribute("successMessage", "Đã cập nhật thông tin cửa hàng.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", "Không lưu được thông tin cửa hàng: " + ex.getMessage());
        }
        return "redirect:/seller/store";
    }

    private void addBadges(Model model) {
        var user = currentUser.get();
        if (user != null) {
            model.addAttribute("unreadMessages", messageService.unreadCount(user.getId()));
            model.addAttribute("unreadNotifications", notificationService.unreadCount(user.getId()));
        }
    }
}
