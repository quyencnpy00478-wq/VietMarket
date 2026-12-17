package com.vietmarket.controller;

import com.vietmarket.dto.ComplaintForm;
import com.vietmarket.dto.TicketForm;
import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.CustomerSupportService;
import com.vietmarket.service.SupportTicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * CỔNG TỰ PHỤC VỤ CỦA KHÁCH HÀNG — /support/**
 *
 * BỔ SUNG: trước đây khách hàng KHÔNG có trang nào để tự gửi yêu cầu hỗ trợ,
 * tự khiếu nại hay tự chat với CSKH — mọi thao tác chỉ làm được từ /cs/**
 * (khu vực nhân viên). Controller này mở đúng phần đó cho khách, tái sử dụng
 * nguyên service/entity/bảng sẵn có.
 *
 * Bảo mật: mọi route yêu cầu đăng nhập; quyền sở hữu dữ liệu được kiểm tra
 * trong CustomerSupportService (chống IDOR).
 */
@Controller
@RequestMapping("/support")
@RequiredArgsConstructor
public class CustomerSupportController {

    private final CustomerSupportService supportService;
    private final SupportTicketService ticketService;
    private final CurrentUser currentUser;

    // ==================== YÊU CẦU HỖ TRỢ ====================

    /** Danh sách yêu cầu hỗ trợ của tôi. */
    @GetMapping
    public String myTickets(Model model) {
        User me = currentUser.require();
        List<SupportTicket> tickets = supportService.myTickets(me);
        model.addAttribute("tickets", tickets);
        model.addAttribute("openCount", tickets.stream().filter(t -> t.getStatus().isOpen()).count());
        model.addAttribute("closedCount", tickets.stream().filter(t -> t.getStatus().isFinished()).count());
        model.addAttribute("unratedCount", tickets.stream()
                .filter(t -> t.getStatus().isFinished() && t.getSatisfactionRating() == null).count());
        model.addAttribute("active", "support");
        return "support/tickets";
    }

    /** Form gửi yêu cầu hỗ trợ mới. */
    @GetMapping("/new")
    public String newTicketForm(@RequestParam(required = false) String categoryCode, Model model) {
        currentUser.require();
        TicketForm form = new TicketForm();
        if (categoryCode != null && !categoryCode.isBlank()) {
            form.setCategoryCode(categoryCode);
        }
        model.addAttribute("form", form);
        model.addAttribute("categories", ticketService.allCategories());
        model.addAttribute("priorities", TicketPriority.values());
        model.addAttribute("active", "support");
        return "support/ticket-form";
    }

    /** Khách gửi yêu cầu hỗ trợ. */
    @PostMapping("/new")
    public String createTicket(@Valid @ModelAttribute("form") TicketForm form,
                               BindingResult binding,
                               Model model,
                               RedirectAttributes ra) {
        User me = currentUser.require();
        if (form.getOrderCode() == null || form.getOrderCode().isBlank()) {
            binding.rejectValue("orderCode", "required", "Vui lòng nhập mã đơn hàng.");
        }
        if (binding.hasErrors()) {
            model.addAttribute("categories", ticketService.allCategories());
            model.addAttribute("priorities", TicketPriority.values());
            model.addAttribute("active", "support");
            return "support/ticket-form";
        }
        try {
            SupportTicket t = supportService.createTicket(me, form);
            ra.addFlashAttribute("success", "Đã gửi yêu cầu hỗ trợ. Mã yêu cầu của bạn là " + t.getCode());
            return "redirect:/support/" + t.getId();
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("categories", ticketService.allCategories());
            model.addAttribute("priorities", TicketPriority.values());
            model.addAttribute("active", "support");
            return "support/ticket-form";
        }
    }

    /** Chi tiết yêu cầu: trạng thái, trao đổi, tệp đính kèm, lịch sử. */
    @GetMapping("/{id}")
    public String ticketDetail(@PathVariable Long id, Model model) {
        User me = currentUser.require();
        SupportTicket t = supportService.myTicket(id, me);
        model.addAttribute("ticket", t);
        // Chỉ hiện trao đổi công khai; ghi chú nội bộ của CSKH bị ẩn
        model.addAttribute("messages", supportService.visibleMessages(t, me));
        model.addAttribute("attachments", supportService.attachmentsOf(t));
        model.addAttribute("canReply", !t.getStatus().isFinished());
        model.addAttribute("canRate", t.getStatus().isFinished() && t.getSatisfactionRating() == null);
        model.addAttribute("active", "support");
        return "support/ticket-detail";
    }

    /** Khách trả lời trong yêu cầu của mình. */
    @PostMapping("/{id}/reply")
    public String reply(@PathVariable Long id,
                        @RequestParam String content,
                        RedirectAttributes ra) {
        try {
            supportService.replyAsCustomer(id, currentUser.require(), content);
            ra.addFlashAttribute("success", "Đã gửi phản hồi của bạn");
        } catch (BusinessException | ForbiddenException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/support/" + id;
    }

    /** Khách đính kèm ảnh/video minh chứng. */
    @PostMapping("/{id}/attach")
    public String attach(@PathVariable Long id,
                         @RequestParam("file") MultipartFile file,
                         RedirectAttributes ra) {
        User me = currentUser.require();
        try {
            SupportTicket t = supportService.myTicket(id, me);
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
            String name = java.util.UUID.randomUUID().toString().replace("-", "")
                    + "_" + (file.getOriginalFilename() == null ? "file"
                    : file.getOriginalFilename().replaceAll("[^A-Za-z0-9._-]", "_"));
            java.nio.file.Path dir = java.nio.file.Paths.get("uploads", "tickets");
            java.nio.file.Files.createDirectories(dir);
            file.transferTo(dir.resolve(name).toAbsolutePath().toFile());
            ticketService.addAttachment(t.getId(), me, "/uploads/tickets/" + name,
                    file.getOriginalFilename(), ct);
            ra.addFlashAttribute("success", "Đã đính kèm tệp minh chứng");
        } catch (BusinessException | ForbiddenException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "Không lưu được tệp: " + ex.getMessage());
        }
        return "redirect:/support/" + id;
    }

    /** Khách chấm điểm chất lượng CSKH (1-5 sao). */
    @PostMapping("/{id}/rate")
    public String rate(@PathVariable Long id,
                       @RequestParam Integer rating,
                       @RequestParam(required = false) String comment,
                       RedirectAttributes ra) {
        try {
            supportService.rate(id, currentUser.require(), rating, comment);
            ra.addFlashAttribute("success", "Cảm ơn bạn đã đánh giá " + rating + " sao");
        } catch (BusinessException | ForbiddenException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/support/" + id;
    }

    /** Khách tự đóng yêu cầu khi đã giải quyết. */
    @PostMapping("/{id}/close")
    public String close(@PathVariable Long id, RedirectAttributes ra) {
        try {
            supportService.closeAsCustomer(id, currentUser.require());
            ra.addFlashAttribute("success", "Đã đóng yêu cầu hỗ trợ");
        } catch (BusinessException | ForbiddenException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/support/" + id;
    }

    // ==================== KHIẾU NẠI ====================

    @GetMapping("/complaints")
    public String myComplaints(Model model) {
        model.addAttribute("complaints", supportService.myComplaints(currentUser.require()));
        model.addAttribute("active", "support");
        return "support/complaints";
    }

    @GetMapping("/complaints/new")
    public String newComplaintForm(Model model) {
        currentUser.require();
        model.addAttribute("form", new ComplaintForm());
        model.addAttribute("active", "support");
        return "support/complaint-form";
    }

    @PostMapping("/complaints/new")
    public String createComplaint(@Valid @ModelAttribute("form") ComplaintForm form,
                                  BindingResult binding,
                                  Model model,
                                  RedirectAttributes ra) {
        User me = currentUser.require();
        if (binding.hasErrors()) {
            model.addAttribute("active", "support");
            return "support/complaint-form";
        }
        try {
            Complaint c = supportService.createComplaint(me, form);
            ra.addFlashAttribute("success", "Đã gửi khiếu nại. Mã khiếu nại của bạn là " + c.getCode());
            return "redirect:/support/complaints/" + c.getId();
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("active", "support");
            return "support/complaint-form";
        }
    }

    @GetMapping("/complaints/{id}")
    public String complaintDetail(@PathVariable Long id, Model model) {
        Complaint c = supportService.myComplaint(id, currentUser.require());
        model.addAttribute("complaint", c);
        model.addAttribute("active", "support");
        return "support/complaint-detail";
    }

    // ==================== CHAT VỚI CSKH ====================

    /** Danh sách cuộc trò chuyện hỗ trợ + mở cuộc mới. */
    @GetMapping("/chat")
    public String chatInbox(Model model) {
        User me = currentUser.require();
        model.addAttribute("conversations", supportService.mySupportChats(me));
        model.addAttribute("staff", supportService.supportAgent());
        model.addAttribute("meId", me.getId());
        model.addAttribute("active", "support");
        return "support/chat";
    }

    @PostMapping("/chat/start")
    public String startChat(RedirectAttributes ra) {
        try {
            Conversation c = supportService.openSupportChat(currentUser.require());
            return "redirect:/support/chat/" + c.getId();
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/support/chat";
        }
    }

    @GetMapping("/chat/{id}")
    public String chatRoom(@PathVariable Long id, Model model) {
        User me = currentUser.require();
        Conversation c = supportService.myChat(id, me);
        supportService.markChatRead(id, me);
        model.addAttribute("conversation", c);
        model.addAttribute("other", c.otherUser(me.getId()));
        model.addAttribute("messages", supportService.chatMessages(id, me));
        model.addAttribute("conversations", supportService.mySupportChats(me));
        model.addAttribute("meId", me.getId());
        model.addAttribute("active", "support");
        return "support/chat-room";
    }

    @PostMapping("/chat/{id}/send")
    public String sendChat(@PathVariable Long id,
                           @RequestParam String content,
                           RedirectAttributes ra) {
        try {
            supportService.sendChat(id, currentUser.require(), content);
        } catch (BusinessException | ForbiddenException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/support/chat/" + id;
    }

    /** Polling tin nhắn mới (giữ nguyên cơ chế AJAX của hệ thống). */
    @GetMapping("/chat/{id}/poll")
    @ResponseBody
    public List<Message> pollChat(@PathVariable Long id) {
        User me = currentUser.require();
        supportService.myChat(id, me);
        return supportService.chatMessages(id, me);
    }
}
