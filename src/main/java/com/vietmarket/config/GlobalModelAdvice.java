package com.vietmarket.config;

import com.vietmarket.entity.User;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.CartService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Bổ sung dữ liệu dùng chung cho MỌI template:
 * số món trong giỏ (badge header) và thông tin người đang đăng nhập.
 */
@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAdvice {

    private final CartService cartService;
    private final CurrentUser currentUser;
    private final org.springframework.core.env.Environment environment;

    @ModelAttribute("googleEnabled")
    public boolean googleEnabled() {
        return GoogleOAuthConfig.isConfigured(environment);
    }

    @ModelAttribute("cartCount")
    public int cartCount(HttpSession session) {
        try {
            return cartService.getCount(session);
        } catch (Exception ex) {
            return 0;
        }
    }

    @ModelAttribute("currentUser")
    public User currentUser() {
        return currentUser.get();
    }
}
