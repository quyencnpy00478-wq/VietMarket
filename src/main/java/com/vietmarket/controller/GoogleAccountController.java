package com.vietmarket.controller;

import com.vietmarket.config.GoogleOAuthConfig;
import com.vietmarket.dto.RegisterForm;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.security.GoogleIdentityFlow;
import com.vietmarket.service.UserService;
import com.vietmarket.util.Provinces;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Instant;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class GoogleAccountController {
    private final UserService users;
    private final CurrentUser currentUser;
    private final Validator validator;
    private final Environment env;

    private boolean googleEnabled() {
        return GoogleOAuthConfig.isConfigured(env);
    }

    @GetMapping("/auth/google")
    public String startAuth() {
        if (!googleEnabled()) {
            return "redirect:/login?google=unconfigured";
        }
        return "redirect:/oauth2/authorization/google";
    }

    @GetMapping("/register/google")
    public String registration(HttpSession session, Model model) {
        var identity = GoogleIdentityFlow.pending(session);
        if (currentUser.isLoggedIn()) return "redirect:/profile";
        if (!googleEnabled() || identity == null || identity.linkAccountId() != null) return "redirect:/login";
        if (!model.containsAttribute("fullName")) model.addAttribute("fullName", identity.name());
        model.addAttribute("googleEmail", identity.email());
        model.addAttribute("googleAvatar", identity.picture());
        model.addAttribute("provinces", Provinces.ALL);
        return "auth/google-register";
    }

    @PostMapping("/register/google")
    public String register(HttpSession session, @RequestParam String fullName, @RequestParam String phone,
                           @RequestParam(defaultValue = "") String province, Model model, RedirectAttributes redirect) {
        var identity = GoogleIdentityFlow.pending(session);
        if (currentUser.isLoggedIn()) return "redirect:/profile";
        if (!googleEnabled() || identity == null || identity.linkAccountId() != null) return "redirect:/login";

        var form = new RegisterForm();
        form.setFullName(fullName.trim());
        form.setPhone(phone.trim());
        form.setEmail(identity.email());
        form.setProvince(province);
        String randomPassword = UUID.randomUUID().toString();
        form.setPassword(randomPassword);
        form.setConfirmPassword(randomPassword);
        model.addAttribute("fullName", fullName);
        model.addAttribute("phone", phone);
        model.addAttribute("selectedProvince", province);
        var errors = validator.validate(form);
        if (!errors.isEmpty()) {
            model.addAttribute("googleErrors", errors.stream().map(error -> error.getMessage()).sorted().toList());
            return registration(session, model);
        }
        try {
            users.registerGoogle(form, identity.subject(), identity.picture());
            session.removeAttribute(GoogleIdentityFlow.IDENTITY);
            redirect.addFlashAttribute("successMessage",
                    "Đã tạo tài khoản Người mua. Bạn có thể đăng nhập ngay bằng Google.");
            return "redirect:/login";
        } catch (BusinessException error) {
            model.addAttribute("googleErrors", java.util.List.of(error.getMessage()));
        } catch (DataIntegrityViolationException error) {
            model.addAttribute("googleErrors", java.util.List.of("Email, số điện thoại hoặc tài khoản Google đã được sử dụng."));
        }
        return registration(session, model);
    }

    @PostMapping("/profile/google/start")
    public String start(HttpSession session) {
        if (!googleEnabled()) return "redirect:/profile";
        Long accountId = currentUser.require().getId();
        session.removeAttribute(GoogleIdentityFlow.IDENTITY);
        session.setAttribute(GoogleIdentityFlow.LINK_INTENT,
                new GoogleIdentityFlow.LinkIntent(accountId, Instant.now().plusSeconds(600)));
        return "redirect:/oauth2/authorization/google";
    }

    @GetMapping("/profile/google/confirm")
    public String confirm(HttpSession session, Model model) {
        var identity = GoogleIdentityFlow.pending(session);
        if (identity == null || !currentUser.require().getId().equals(identity.linkAccountId())) return "redirect:/profile";
        model.addAttribute("googleEmail", identity.email());
        model.addAttribute("googleAvatar", identity.picture());
        return "auth/google-confirm";
    }

    @PostMapping("/profile/google/confirm")
    public String link(HttpSession session, RedirectAttributes redirect) {
        var identity = GoogleIdentityFlow.pending(session);
        Long accountId = currentUser.require().getId();
        if (identity == null || !accountId.equals(identity.linkAccountId())) return "redirect:/profile";
        session.removeAttribute(GoogleIdentityFlow.IDENTITY);
        try {
            users.linkGoogle(accountId, identity.email(), identity.subject(), identity.picture());
            redirect.addFlashAttribute("successMessage", "Đã liên kết tài khoản Google.");
        } catch (BusinessException error) {
            redirect.addFlashAttribute("errorMessage", error.getMessage());
        } catch (DataIntegrityViolationException error) {
            redirect.addFlashAttribute("errorMessage", "Tài khoản Google này đã được liên kết.");
        }
        return "redirect:/profile";
    }
}
