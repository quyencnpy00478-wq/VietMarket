package com.vietmarket.controller;

import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.repository.*;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.AdminAuditService;
import com.vietmarket.service.SupportTicketService;
import com.vietmarket.service.UserService;
import com.vietmarket.service.ComplaintService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * KHU QUẢN TRỊ CSKH DÀNH CHO ADMIN — /admin/support/**
 *
 * BỔ SUNG: trước đây không có trang nào để Admin
 *  - xem danh sách nhân viên CSKH và cấp/thu hồi quyền,
 *  - xem các yêu cầu hỗ trợ / khiếu nại đã được CSKH chuyển cấp (ESCALATED).
 * (Sidebar CSKH có nhắc "/admin/tickets/{id}" trong thông báo nhưng route đó
 *  chưa từng tồn tại -> link chết. Nay đã có.)
 */
@Controller
@RequestMapping("/admin/support")
@RequiredArgsConstructor
public class AdminSupportController {

    private final UserRepository userRepository;
    private final UserService userService;
    private final SupportTicketService ticketService;
    private final ComplaintService complaintService;
    private final AdminAuditService adminAuditService;
    private final CurrentUser currentUser;

    @GetMapping("/staff/new")
    public String newStaff(Model model) {
        model.addAttribute("registerForm", new com.vietmarket.dto.RegisterForm());
        model.addAttribute("provinces", com.vietmarket.util.Provinces.ALL);
        return "admin/support-staff-form";
    }

    @PostMapping("/staff/new")
    public String createStaff(@jakarta.validation.Valid @ModelAttribute("registerForm") com.vietmarket.dto.RegisterForm form,
                              org.springframework.validation.BindingResult binding, Model model, RedirectAttributes redirect) {
        if (!binding.hasErrors()) {
            try {
                var admin = currentUser.require();
                var staff = userService.createSupportAccount(form, admin);
                adminAuditService.record(admin, "CREATE_CS", "USER", staff.getId(), "Tạo tài khoản CSKH");
                redirect.addFlashAttribute("success", "Đã tạo tài khoản CSKH.");
                return "redirect:/admin/support/staff";
            } catch (BusinessException ex) {
                model.addAttribute("errorMessage", ex.getMessage());
            }
        }
        model.addAttribute("provinces", com.vietmarket.util.Provinces.ALL);
        return "admin/support-staff-form";
    }

    // ==================== NHÂN VIÊN CSKH ====================

    /** Danh sách nhân viên CSKH + khối lượng việc đang phụ trách. */
    @GetMapping({"", "/", "/staff"})
    public String staff(Model model) {
        List<User> staffList = userRepository.findByRoleName("CUSTOMER_SERVICE");
        List<User> admins = userRepository.findByRoleName("ADMIN");

        model.addAttribute("staffList", staffList);
        model.addAttribute("admins", admins);

        // Thống kê chất lượng theo từng nhân viên (tái sử dụng query sẵn có)
        addStaffMetrics(model);
        model.addAttribute("avgSatisfaction", ticketService.avgSatisfaction());
        model.addAttribute("ratedCount", ticketService.countRated());
        model.addAttribute("satisfactionDist", ticketService.satisfactionDistribution());

        // Ticket / khiếu nại đang mở
        model.addAttribute("openTickets", ticketService.countOpen());
        model.addAttribute("escalatedTickets", ticketService.countByStatus(TicketStatus.ESCALATED));
        model.addAttribute("escalatedComplaints", complaintService.countByStatus(ComplaintStatus.ESCALATED));

        model.addAttribute("active", "support-staff");
        return "admin/support-staff";
    }

    /** Tìm người dùng để cấp quyền CSKH. */
    @GetMapping("/staff/search")
    public String searchUsers(@RequestParam(required = false) String q, Model model) {
        Page<User> found = (q == null || q.isBlank())
                ? userRepository.findAll(PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "id")))
                : userRepository.search(q, PageRequest.of(0, 20));
        model.addAttribute("found", found.getContent());
        model.addAttribute("q", q);
        model.addAttribute("staffList", userRepository.findByRoleName("CUSTOMER_SERVICE"));
        addStaffMetrics(model);
        model.addAttribute("active", "support-staff");
        return "admin/support-staff";
    }

    /** Cấp quyền nhân viên CSKH. */
    private void addStaffMetrics(Model model) {
        model.addAttribute("staffMetrics", ticketService.staffMetrics().stream()
                .collect(java.util.stream.Collectors.toMap(SupportTicketService.StaffMetrics::id, row -> row)));
    }

    @PostMapping("/staff/{id}/grant")
    public String grant(@PathVariable Long id, RedirectAttributes ra) {
        try {
            User admin = currentUser.require();
            User u = userRepository.findById(id)
                    .orElseThrow(() -> new BusinessException("Không tìm thấy tài khoản"));
            if (u.isAdmin()) {
                throw new BusinessException("Tài khoản này đã là quản trị viên, không cần cấp quyền CSKH");
            }
            if ("CUSTOMER_SERVICE".equals(u.getRole() == null ? "" : u.getRole().getName())) {
                throw new BusinessException("Tài khoản này đã là nhân viên CSKH");
            }
            User updated = userService.grantCustomerServiceRole(id, admin.getId());
            adminAuditService.record(admin, "GRANT_CS", "USER", updated.getId(),
                    "Cấp quyền CUSTOMER_SERVICE cho " + updated.getEmail());
            ra.addFlashAttribute("success", "Đã cấp quyền CSKH cho " + updated.getEmail());
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/support/staff";
    }

    /** Thu hồi quyền CSKH. */
    @PostMapping("/staff/{id}/revoke")
    public String revoke(@PathVariable Long id, RedirectAttributes ra) {
        try {
            User admin = currentUser.require();
            User u = userRepository.findById(id)
                    .orElseThrow(() -> new BusinessException("Không tìm thấy tài khoản"));
            if (u.isAdmin()) {
                throw new BusinessException("Không thể thu hồi quyền của quản trị viên");
            }
            if (u.getId().equals(admin.getId())) {
                throw new BusinessException("Không thể tự thu hồi quyền của chính mình");
            }
            User updated = userService.revokeCustomerServiceRole(id, admin.getId());
            adminAuditService.record(admin, "REVOKE_CS", "USER", updated.getId(),
                    "Thu hồi quyền CUSTOMER_SERVICE của " + updated.getEmail());
            ra.addFlashAttribute("success", "Đã thu hồi quyền CSKH của " + updated.getEmail());
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/support/staff";
    }

    // ==================== TICKET / KHIẾU NẠI CHUYỂN CẤP ====================

    /** Yêu cầu hỗ trợ đã chuyển cấp lên Admin. */
    @GetMapping("/tickets")
    public String escalatedTickets(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("tickets", ticketService.search(null, TicketStatus.ESCALATED, null, null,
                PageRequest.of(Math.max(0, page), 15, Sort.by(Sort.Direction.DESC, "createdAt"))));
        model.addAttribute("active", "support-staff");
        return "admin/support-tickets";
    }

    /** Khiếu nại đã chuyển cấp lên Admin. */
    @GetMapping("/complaints")
    public String escalatedComplaints(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("complaints", complaintService.search(null, ComplaintStatus.ESCALATED, null,
                PageRequest.of(Math.max(0, page), 15, Sort.by(Sort.Direction.DESC, "createdAt"))));
        model.addAttribute("active", "support-staff");
        return "admin/support-complaints";
    }

    /** Admin xử lý dứt điểm một yêu cầu đã chuyển cấp. */
    @PostMapping("/tickets/{id}/resolve")
    public String resolveTicket(@PathVariable Long id,
                                @RequestParam(required = false) String note,
                                RedirectAttributes ra) {
        try {
            User admin = currentUser.require();
            ticketService.changeStatus(id, TicketStatus.RESOLVED, admin,
                    note == null || note.isBlank() ? "Admin xử lý và giải quyết" : note);
            adminAuditService.record(admin, "RESOLVE_TICKET", "SUPPORT_TICKET", id,
                    "Admin giải quyết yêu cầu hỗ trợ #" + id);
            ra.addFlashAttribute("success", "Đã giải quyết yêu cầu hỗ trợ");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/support/tickets";
    }

    /** Admin xử lý dứt điểm một khiếu nại đã chuyển cấp. */
    @PostMapping("/complaints/{id}/resolve")
    public String resolveComplaint(@PathVariable Long id,
                                   @RequestParam(required = false) String resolution,
                                   RedirectAttributes ra) {
        try {
            User admin = currentUser.require();
            complaintService.update(id, ComplaintStatus.RESOLVED, null,
                    resolution == null || resolution.isBlank() ? "Admin đã xử lý dứt điểm" : resolution,
                    admin);
            adminAuditService.record(admin, "RESOLVE_COMPLAINT", "COMPLAINT", id,
                    "Admin giải quyết khiếu nại #" + id);
            ra.addFlashAttribute("success", "Đã giải quyết khiếu nại");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/support/complaints";
    }
}
