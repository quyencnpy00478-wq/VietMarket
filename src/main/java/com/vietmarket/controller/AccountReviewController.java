package com.vietmarket.controller;

import com.vietmarket.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class AccountReviewController {
    private final CurrentUser currentUser;

    @GetMapping("/account/status")
    public String status(Model model) {
        model.addAttribute("account", currentUser.require());
        return "auth/account-status";
    }

    @GetMapping("/admin/account-requests")
    public String previousAdminRequests() {
        return "redirect:/admin/users";
    }

    @GetMapping("/cs/account-requests")
    public String previousSupportRequests() {
        return "redirect:/cs/customers";
    }
}
