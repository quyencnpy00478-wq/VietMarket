package com.vietmarket.controller;

import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.CustomerCareService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Quản lý khách hàng dành cho CSKH. */
@Controller
@RequestMapping("/cs/customers")
@RequiredArgsConstructor
public class CsCustomerController {

    private final CustomerCareService customerCareService;
    private final CurrentUser currentUser;
    private final com.vietmarket.service.AccountReviewService accountReviewService;

    @PostMapping("/{id}/suspension-recommendation")
    public String recommendSuspension(@PathVariable Long id, @RequestParam String reason,
                                       RedirectAttributes redirect) {
        try {
            accountReviewService.recommendSuspension(currentUser.require(), id, reason.strip());
            redirect.addFlashAttribute("success", "Đã gửi đề xuất cho Admin.");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/cs/customers/" + id;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) String role,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        Page<User> result = customerCareService.search(q, role,
                PageRequest.of(Math.max(0, page), 15, Sort.by(Sort.Direction.DESC, "createdAt")));
        model.addAttribute("customers", result);
        model.addAttribute("q", q);
        model.addAttribute("role", role);
        model.addAttribute("active", "customers");
        return "cs/customers/list";
    }

    /** Hồ sơ khách: thông tin, lịch sử mua, khiếu nại, hỗ trợ, ghi chú. */
    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        User customer = customerCareService.findById(id);
        model.addAttribute("customer", customer);
        model.addAttribute("summary", customerCareService.summary(id));
        model.addAttribute("purchases", customerCareService.purchaseHistory(id));
        model.addAttribute("sales", customerCareService.salesHistory(id));
        model.addAttribute("complaints", customerCareService.complaintHistory(id));
        model.addAttribute("tickets", customerCareService.supportHistory(id));
        model.addAttribute("returns", customerCareService.returnHistory(id));
        model.addAttribute("notes", customerCareService.notes(id));
        model.addAttribute("active", "customers");
        return "cs/customers/detail";
    }

    /** Thêm ghi chú chăm sóc. */
    @PostMapping("/{id}/notes")
    public String addNote(@PathVariable Long id,
                          @RequestParam String note,
                          RedirectAttributes ra) {
        try {
            customerCareService.addNote(id, currentUser.require(), note);
            ra.addFlashAttribute("success", "Đã lưu ghi chú chăm sóc");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/cs/customers/" + id;
    }
}
