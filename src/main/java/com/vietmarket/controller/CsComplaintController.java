package com.vietmarket.controller;

import com.vietmarket.dto.ComplaintForm;
import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.ComplaintService;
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

/** Quản lý khiếu nại và tranh chấp. */
@Controller
@RequestMapping("/cs/complaints")
@RequiredArgsConstructor
public class CsComplaintController {

    private final ComplaintService service;
    private final CurrentUser currentUser;

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String type,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        ComplaintStatus st = null;
        if (status != null && !status.isBlank()) {
            try {
                st = ComplaintStatus.valueOf(status.trim().toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                st = null;
            }
        }
        Page<Complaint> result = service.search(q, st, type,
                PageRequest.of(Math.max(0, page), 15, Sort.by(Sort.Direction.DESC, "createdAt")));
        model.addAttribute("complaints", result);
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("type", type);
        model.addAttribute("statuses", ComplaintStatus.values());
        model.addAttribute("active", "complaints");
        return "cs/complaints/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new ComplaintForm());
        model.addAttribute("active", "complaints");
        return "cs/complaints/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") ComplaintForm form,
                         BindingResult binding,
                         Model model,
                         RedirectAttributes ra) {
        if (binding.hasErrors()) {
            model.addAttribute("active", "complaints");
            return "cs/complaints/form";
        }
        try {
            Complaint c = service.create(form, currentUser.require());
            ra.addFlashAttribute("successMessage", "Đã ghi nhận khiếu nại " + c.getCode());
            return "redirect:/cs/complaints/" + c.getId();
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("active", "complaints");
            return "cs/complaints/form";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("complaint", service.findById(id));
        model.addAttribute("statuses", ComplaintStatus.values());
        model.addAttribute("active", "complaints");
        return "cs/complaints/detail";
    }

    /** Cập nhật trạng thái + ghi nhận ý kiến hai bên + phương án xử lý. */
    @PostMapping("/{id}/update")
    public String update(@PathVariable Long id,
                         @RequestParam(required = false) String status,
                         @RequestParam(required = false) String accusedStatement,
                         @RequestParam(required = false) String resolution,
                         RedirectAttributes ra) {
        try {
            ComplaintStatus st = null;
            if (status != null && !status.isBlank()) {
                st = ComplaintStatus.valueOf(status.trim().toUpperCase(java.util.Locale.ROOT));
            }
            service.update(id, st, accusedStatement, resolution, currentUser.require());
            ra.addFlashAttribute("successMessage", "Đã cập nhật khiếu nại");
        } catch (IllegalArgumentException ex) {
            ra.addFlashAttribute("errorMessage", "Trạng thái không hợp lệ");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/cs/complaints/" + id;
    }

    /** Chuyển Admin khi vượt quyền hạn. */
    @PostMapping("/{id}/escalate")
    public String escalate(@PathVariable Long id,
                           @RequestParam(required = false) String reason,
                           RedirectAttributes ra) {
        try {
            service.escalate(id, currentUser.require(), reason);
            ra.addFlashAttribute("successMessage", "Đã chuyển khiếu nại lên quản trị viên");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/cs/complaints/" + id;
    }
}
