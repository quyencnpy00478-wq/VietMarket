package com.vietmarket.controller;

import com.vietmarket.dto.ForgotPasswordForm;
import com.vietmarket.dto.LoginForm;
import com.vietmarket.dto.RegisterForm;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.service.UserService;
import com.vietmarket.util.Provinces;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Locale;

/**
 * Đăng ký / đăng nhập / quên mật khẩu.
 * Việc xác thực thật do Spring Security xử lý ở URL POST /login (xem SecurityConfig).
 */
@Controller
@RequiredArgsConstructor
public class AuthController {

    private static final String RESET_EMAIL = "passwordResetEmail";
    private final UserService userService;

    @GetMapping("/login")
    public String loginPage(Model model) {
        if (!model.containsAttribute("loginForm")) {
            model.addAttribute("loginForm", new LoginForm());
        }
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        if (!model.containsAttribute("registerForm")) {
            model.addAttribute("registerForm", new RegisterForm());
        }
        model.addAttribute("provinces", Provinces.ALL);
        return "auth/register";
    }

    /** Xử lý đăng ký: validate form, kiểm tra trùng, mã hóa mật khẩu, lưu DB. */
    @PostMapping("/register")
    public String doRegister(@Valid @ModelAttribute("registerForm") RegisterForm form,
                             BindingResult binding,
                             Model model,
                             RedirectAttributes ra) {
        model.addAttribute("provinces", Provinces.ALL);

        if (binding.hasErrors()) {
            return "auth/register";
        }
        if (!form.isPasswordConfirmed()) {
            binding.rejectValue("confirmPassword", "mismatch", "Mật khẩu xác nhận không khớp");
            return "auth/register";
        }
        try {
            userService.register(form);
            ra.addFlashAttribute("successMessage",
                    "Đăng ký tài khoản thành công. Bạn có thể đăng nhập ngay.");
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/register";
        } catch (DataIntegrityViolationException ex) {
            model.addAttribute("errorMessage", "Email hoặc số điện thoại đã được đăng ký.");
            return "auth/register";
        }
        return "redirect:/login";
    }

    @GetMapping("/forgot-password")
    public String forgotPage(@RequestParam(defaultValue = "false") boolean changeEmail,
                             HttpSession session, Model model) {
        if (changeEmail) {
            session.removeAttribute(RESET_EMAIL);
        }
        model.addAttribute("resetEmail", session.getAttribute(RESET_EMAIL));
        model.addAttribute("forgotPasswordForm", new ForgotPasswordForm());
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password/request")
    public String requestPasswordCode(@RequestParam String email, HttpSession session,
                                      RedirectAttributes redirect) {
        String registeredEmail = email.strip().toLowerCase(Locale.ROOT);
        if (registeredEmail.length() > 150 || !registeredEmail.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            redirect.addFlashAttribute("errorMessage", "Vui lòng nhập email đã đăng ký hợp lệ.");
            return "redirect:/forgot-password";
        }
        try {
            userService.requestPasswordReset(registeredEmail);
            session.setAttribute(RESET_EMAIL, registeredEmail);
            redirect.addFlashAttribute("successMessage",
                    "Nếu email đã đăng ký, hãy kiểm tra hộp thư đến hoặc thư rác để lấy mã.");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/forgot-password";
    }

    /** Đặt lại mật khẩu bằng mã dùng một lần gửi qua email. */
    @PostMapping("/forgot-password")
    public String doForgot(@Valid @ModelAttribute("forgotPasswordForm") ForgotPasswordForm form,
                           BindingResult binding, HttpSession session,
                           Model model, RedirectAttributes ra) {
        String email = (String) session.getAttribute(RESET_EMAIL);
        if (email == null) {
            return "redirect:/forgot-password";
        }
        model.addAttribute("resetEmail", email);
        if (binding.hasErrors()) {
            return "auth/forgot-password";
        }
        if (!form.isPasswordConfirmed()) {
            binding.rejectValue("confirmPassword", "mismatch", "Mật khẩu xác nhận không khớp");
            return "auth/forgot-password";
        }
        try {
            userService.resetPassword(email, form.getCode(), form.getNewPassword());
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/forgot-password";
        }
        session.removeAttribute(RESET_EMAIL);
        ra.addFlashAttribute("successMessage", "Đặt lại mật khẩu thành công. Vui lòng đăng nhập lại.");
        return "redirect:/login";
    }
}
