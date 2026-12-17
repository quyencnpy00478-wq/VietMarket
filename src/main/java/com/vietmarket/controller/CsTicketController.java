package com.vietmarket.controller;

import com.vietmarket.dto.TicketForm;
import com.vietmarket.dto.TicketReplyForm;
import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.CustomerCareService;
import com.vietmarket.service.SupportTicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** Quản lý yêu cầu hỗ trợ (ticket) cho CSKH. */
@Controller
@RequestMapping("/cs/tickets")
@RequiredArgsConstructor
public class CsTicketController {

    private final SupportTicketService ticketService;
    private final CustomerCareService customerCareService;
    private final CurrentUser currentUser;

    /** Danh sách + tìm kiếm + lọc + phân trang. */
    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) Long categoryId,
                       @RequestParam(required = false) Long assignedId,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        TicketStatus st = parseStatus(status);
        int safePage = Math.max(0, page);
        Page<SupportTicket> result = ticketService.search(q, st, categoryId, assignedId,
                PageRequest.of(safePage, 15, Sort.by(Sort.Direction.DESC, "createdAt")));

        model.addAttribute("tickets", result);
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("assignedId", assignedId);
        model.addAttribute("statuses", TicketStatus.values());
        model.addAttribute("categories", ticketService.allCategories());
        model.addAttribute("staff", ticketService.csStaff());
        model.addAttribute("active", "tickets");
        return "cs/tickets/list";
    }

    /** Form tạo ticket mới (CSKH tạo hộ khách). */
    @GetMapping("/new")
    public String createForm(@RequestParam(required = false) Long customerId, Model model) {
        TicketForm form = new TicketForm();
        form.setCustomerId(customerId);
        model.addAttribute("form", form);
        model.addAttribute("categories", ticketService.allCategories());
        model.addAttribute("priorities", TicketPriority.values());
        model.addAttribute("customers", customerCareService.recentCustomers(50));
        model.addAttribute("active", "tickets");
        return "cs/tickets/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") TicketForm form,
                         BindingResult binding,
                         Model model,
                         RedirectAttributes ra) {
        if (form.getCustomerId() == null) {
            binding.rejectValue("customerId", "required", "Vui lòng chọn khách hàng");
        }
        if (binding.hasErrors()) {
            model.addAttribute("categories", ticketService.allCategories());
            model.addAttribute("priorities", TicketPriority.values());
            model.addAttribute("customers", customerCareService.recentCustomers(50));
            model.addAttribute("active", "tickets");
            return "cs/tickets/form";
        }
        try {
            User customer = customerCareService.findById(form.getCustomerId());
            SupportTicket t = ticketService.create(customer, form, currentUser.require());
            ra.addFlashAttribute("success", "Đã tạo yêu cầu hỗ trợ " + t.getCode());
            return "redirect:/cs/tickets/" + t.getId();
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("categories", ticketService.allCategories());
            model.addAttribute("priorities", TicketPriority.values());
            model.addAttribute("customers", customerCareService.recentCustomers(50));
            model.addAttribute("active", "tickets");
            return "cs/tickets/form";
        }
    }

    /** Chi tiết ticket: nội dung, trao đổi, ghi chú nội bộ, lịch sử xử lý. */
    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        SupportTicket t = ticketService.findById(id);
        model.addAttribute("ticket", t);
        model.addAttribute("messages", ticketService.messagesOf(id));
        model.addAttribute("history", ticketService.historyOf(id));
        model.addAttribute("assignments", ticketService.assignmentsOf(id));
        model.addAttribute("attachments", ticketService.attachmentsOf(id));
        model.addAttribute("statuses", TicketStatus.values());
        model.addAttribute("staff", ticketService.csStaff());
        model.addAttribute("replyForm", new TicketReplyForm());
        model.addAttribute("active", "tickets");
        return "cs/tickets/detail";
    }

    /** Tiếp nhận ticket. */
    @PostMapping("/{id}/take")
    public String take(@PathVariable Long id, RedirectAttributes ra) {
        try {
            ticketService.take(id, currentUser.require());
            ra.addFlashAttribute("success", "Đã tiếp nhận yêu cầu");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/cs/tickets/" + id;
    }

    /** Phân công nhân viên xử lý. */
    @PostMapping("/{id}/assign")
    public String assign(@PathVariable Long id,
                         @RequestParam Long staffId,
                         @RequestParam(required = false) String note,
                         RedirectAttributes ra) {
        try {
            ticketService.assign(id, staffId, currentUser.require(), note);
            ra.addFlashAttribute("success", "Đã phân công nhân viên xử lý");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/cs/tickets/" + id;
    }

    /** Cập nhật trạng thái. */
    @PostMapping("/{id}/status")
    public String changeStatus(@PathVariable Long id,
                               @RequestParam String status,
                               @RequestParam(required = false) String note,
                               RedirectAttributes ra) {
        try {
            TicketStatus st = parseStatus(status);
            if (st == null) {
                throw new BusinessException("Trạng thái không hợp lệ");
            }
            ticketService.changeStatus(id, st, currentUser.require(), note);
            ra.addFlashAttribute("success", "Đã cập nhật trạng thái: " + st.getLabel());
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/cs/tickets/" + id;
    }

    /** Chuyển Admin. */
    @PostMapping("/{id}/escalate")
    public String escalate(@PathVariable Long id,
                           @RequestParam(required = false) String reason,
                           RedirectAttributes ra) {
        try {
            ticketService.escalate(id, currentUser.require(), reason);
            ra.addFlashAttribute("success", "Đã chuyển yêu cầu lên quản trị viên");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/cs/tickets/" + id;
    }

    /** Trả lời khách hoặc ghi chú nội bộ. */
    @PostMapping("/{id}/reply")
    public String reply(@PathVariable Long id,
                        @Valid @ModelAttribute("replyForm") TicketReplyForm form,
                        BindingResult binding,
                        RedirectAttributes ra) {
        if (binding.hasErrors()) {
            ra.addFlashAttribute("error", "Nội dung không hợp lệ");
            return "redirect:/cs/tickets/" + id;
        }
        try {
            ticketService.addMessage(id, currentUser.require(), form.getContent(), form.isInternalNote());
            ra.addFlashAttribute("success", form.isInternalNote()
                    ? "Đã thêm ghi chú nội bộ" : "Đã gửi phản hồi cho khách hàng");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/cs/tickets/" + id;
    }

    /** Đính kèm ảnh/video minh chứng. */
    @PostMapping("/{id}/attach")
    public String attach(@PathVariable Long id,
                         @RequestParam("file") MultipartFile file,
                         RedirectAttributes ra) {
        try {
            if (file == null || file.isEmpty()) {
                throw new BusinessException("Vui lòng chọn tệp cần đính kèm");
            }
            if (file.getSize() > 10L * 1024 * 1024) {
                throw new BusinessException("Tệp vượt quá giới hạn 10MB");
            }
            String ct = file.getContentType() == null ? "" : file.getContentType();
            if (!ct.startsWith("image/") && !ct.startsWith("video/")) {
                throw new BusinessException("Chỉ chấp nhận ảnh hoặc video minh chứng");
            }
            // Lưu tạm vào thư mục uploads của ứng dụng
            String name = java.util.UUID.randomUUID().toString().replace("-", "")
                    + "_" + (file.getOriginalFilename() == null ? "file" : file.getOriginalFilename());
            java.nio.file.Path dir = java.nio.file.Paths.get("uploads", "tickets");
            java.nio.file.Files.createDirectories(dir);
            java.nio.file.Path target = dir.resolve(name);
            file.transferTo(target.toAbsolutePath().toFile());

            ticketService.addAttachment(id, currentUser.require(),
                    "/uploads/tickets/" + name, file.getOriginalFilename(), ct);
            ra.addFlashAttribute("success", "Đã đính kèm tệp minh chứng");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "Không lưu được tệp: " + ex.getMessage());
        }
        return "redirect:/cs/tickets/" + id;
    }

    private TicketStatus parseStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return TicketStatus.valueOf(raw.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
