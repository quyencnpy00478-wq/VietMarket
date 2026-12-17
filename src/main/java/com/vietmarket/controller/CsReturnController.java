package com.vietmarket.controller;

import com.vietmarket.dto.ReturnForm;
import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.ReturnRefundService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Quản lý đổi trả và hoàn tiền. */
@Controller
@RequestMapping("/cs/returns")
@RequiredArgsConstructor
public class CsReturnController {

    private final ReturnRefundService service;
    private final CurrentUser currentUser;

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) String status,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        ReturnStatus st = null;
        if (status != null && !status.isBlank()) {
            try {
                st = ReturnStatus.valueOf(status.trim().toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                st = null;
            }
        }
        Page<ReturnRequest> result = service.searchReturns(q, st,
                PageRequest.of(Math.max(0, page), 15, Sort.by(Sort.Direction.DESC, "createdAt")));
        model.addAttribute("returns", result);
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("statuses", ReturnStatus.values());
        model.addAttribute("active", "returns");
        return "cs/returns/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        requireSupport();
        model.addAttribute("form", new ReturnForm());
        model.addAttribute("active", "returns");
        return "cs/returns/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") ReturnForm form,
                         BindingResult binding,
                         Model model,
                         RedirectAttributes ra) {
        requireSupport();
        if (binding.hasErrors()) {
            model.addAttribute("active", "returns");
            return "cs/returns/form";
        }
        try {
            ReturnRequest r = service.createReturn(form, currentUser.require());
            ra.addFlashAttribute("successMessage", "Đã tạo yêu cầu đổi trả " + r.getCode());
            return "redirect:/cs/returns/" + r.getId();
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("active", "returns");
            return "cs/returns/form";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        ReturnRequest r = service.findReturn(id);
        model.addAttribute("ret", r);
        model.addAttribute("refunds", service.refundsForReturn(r.getId()));
        model.addAttribute("canCoordinatePickup", !currentUser.require().isAdmin());
        model.addAttribute("active", "returns");
        return "cs/returns/detail";
    }

    // ==================== HOÀN TIỀN ====================

    @GetMapping("/refunds")
    public String refunds(@RequestParam(required = false) String q,
                          @RequestParam(required = false) String status,
                          @RequestParam(defaultValue = "0") int page,
                          Model model) {
        RefundStatus st = null;
        if (status != null && !status.isBlank()) {
            try {
                st = RefundStatus.valueOf(status.trim().toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                st = null;
            }
        }
        Page<RefundRequest> result = service.searchRefunds(q, st,
                PageRequest.of(Math.max(0, page), 15, Sort.by(Sort.Direction.DESC, "createdAt")));
        model.addAttribute("refunds", result);
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("statuses", RefundStatus.values());
        model.addAttribute("active", "refunds");
        return "cs/returns/refunds";
    }
    private void requireSupport() {
        User actor = currentUser.require();
        if (!actor.isCustomerService() || actor.isAdmin()) {
            throw new ForbiddenException("Chỉ nhân viên CSKH được tạo hộ yêu cầu đổi trả.");
        }
    }
}
