package com.vietmarket.controller;

import com.vietmarket.dto.FaqForm;
import com.vietmarket.entity.Faq;
import com.vietmarket.entity.User;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.FaqService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Quản lý FAQ: xem, tìm, tạo câu trả lời mẫu, đề xuất câu hỏi mới cho Admin. */
@Controller
@RequestMapping("/cs/faq")
@RequiredArgsConstructor
public class CsFaqController {

    private final FaqService faqService;
    private final CurrentUser currentUser;

    @GetMapping
    public String list(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("faqs", faqService.search(q));
        model.addAttribute("proposals", faqService.proposals());
        model.addAttribute("q", q);
        model.addAttribute("active", "faq");
        return "cs/faq/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new FaqForm());
        model.addAttribute("active", "faq");
        return "cs/faq/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") FaqForm form,
                         BindingResult binding,
                         Model model,
                         RedirectAttributes ra) {
        if (binding.hasErrors()) {
            model.addAttribute("active", "faq");
            return "cs/faq/form";
        }
        try {
            User me = currentUser.require();
            // CSKH tạo ra là đề xuất; ADMIN tạo thì đăng luôn
            faqService.create(form, me, me.isAdmin());
            ra.addFlashAttribute("successMessage", me.isAdmin()
                    ? "Đã đăng câu hỏi mới" : "Đã gửi đề xuất câu hỏi, chờ quản trị viên duyệt");
            return "redirect:/cs/faq";
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("active", "faq");
            return "cs/faq/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Faq f = faqService.findById(id);
        FaqForm form = new FaqForm();
        form.setQuestion(f.getQuestion());
        form.setAnswer(f.getAnswer());
        form.setCategory(f.getCategory());
        form.setSortOrder(f.getSortOrder());
        form.setActive(f.isActive());
        model.addAttribute("form", form);
        model.addAttribute("faqId", id);
        model.addAttribute("active", "faq");
        return "cs/faq/form";
    }

    @PostMapping("/{id}/edit")
    public String edit(@PathVariable Long id,
                       @Valid @ModelAttribute("form") FaqForm form,
                       BindingResult binding,
                       Model model,
                       RedirectAttributes ra) {
        if (binding.hasErrors()) {
            model.addAttribute("faqId", id);
            model.addAttribute("active", "faq");
            return "cs/faq/form";
        }
        try {
            faqService.update(id, form, currentUser.require());
            ra.addFlashAttribute("successMessage", "Đã cập nhật câu hỏi");
            return "redirect:/cs/faq";
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("faqId", id);
            model.addAttribute("active", "faq");
            return "cs/faq/form";
        }
    }

    /** Admin duyệt câu hỏi đề xuất. */
    @PostMapping("/{id}/approve")
    public String approve(@PathVariable Long id, RedirectAttributes ra) {
        try {
            faqService.approve(id, currentUser.require());
            ra.addFlashAttribute("successMessage", "Đã duyệt và đăng câu hỏi");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/cs/faq";
    }
}
