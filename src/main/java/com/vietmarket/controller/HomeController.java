package com.vietmarket.controller;

import com.vietmarket.entity.Product;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.*;
import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/**
 * Trang chủ VIETMARKET.
 * Gom đủ các khối theo yêu cầu: banner, danh mục, sản phẩm mới,
 * nổi bật, đang trao đổi, giá tốt, gần bạn.
 */
@Controller
@RequiredArgsConstructor
public class HomeController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final MessageService messageService;
    private final NotificationService notificationService;
    private final CurrentUser currentUser;

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("categories", categoryService.findAllActive());

        List<Product> latest = productService.latest();
        model.addAttribute("latestProducts", latest);
        model.addAttribute("featuredProducts", productService.featured());
        model.addAttribute("exchangeProducts", productService.exchanging());
        model.addAttribute("bestSelling", productService.bestSelling());
        model.addAttribute("discountProducts", productService.discounted());

        // "Sản phẩm gần bạn": dựa theo tỉnh/thành của người đang đăng nhập
        var user = currentUser.get();
        String province = user != null ? user.getProvince() : null;
        model.addAttribute("nearbyProducts", productService.nearby(province));
        model.addAttribute("nearbyProvince", province);

        // Badge trên header
        if (user != null) {
            model.addAttribute("unreadMessages", messageService.unreadCount(user.getId()));
            model.addAttribute("unreadNotifications", notificationService.unreadCount(user.getId()));
        }
        return "index";
    }

    /** Trang báo không có quyền. */
    @RequestMapping("/403")
    public String forbidden(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        return "error/403";
    }
}
