package com.vietmarket.controller;

import com.vietmarket.entity.*;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;


/**
 * Dashboard + báo cáo thống kê của nhân viên CSKH.
 * Chỉ CUSTOMER_SERVICE và ADMIN vào được (xem SecurityConfig: /cs/**).
 */
@Controller
@RequestMapping("/cs")
@RequiredArgsConstructor
public class CsDashboardController {

    private final SupportTicketService ticketService;
    private final ReturnRefundService returnRefundService;
    private final ComplaintService complaintService;
    private final CsChatService chatService;
    private final CurrentUser currentUser;

    /** Trang tổng quan CSKH. */
    @GetMapping({"", "/", "/dashboard"})
    public String dashboard(Model model) {
        User me = currentUser.require();

        // 5 chỉ số chính theo yêu cầu
        model.addAttribute("totalTickets", ticketService.countAll());
        model.addAttribute("newTickets", ticketService.countByStatus(TicketStatus.NEW));
        model.addAttribute("inProgressTickets",
                ticketService.countByStatus(TicketStatus.IN_PROGRESS)
                        + ticketService.countByStatus(TicketStatus.ASSIGNED));
        model.addAttribute("resolvedTickets",
                ticketService.countByStatus(TicketStatus.RESOLVED)
                        + ticketService.countByStatus(TicketStatus.CLOSED));
        model.addAttribute("overdueTickets", ticketService.countOverdue());

        // Biểu đồ
        var dailyChart = ticketService.last14Days();
        var monthlyChart = ticketService.monthsThisYear();
        model.addAttribute("dailyChart", dailyChart);
        model.addAttribute("monthlyChart", monthlyChart);
        model.addAttribute("dailyMax", maxOf(dailyChart));
        model.addAttribute("monthlyMax", maxOf(monthlyChart));
        model.addAttribute("categoryChart", ticketService.countByCategory());

        // Hài lòng khách hàng
        Double avg = ticketService.avgSatisfaction();
        model.addAttribute("avgSatisfaction", avg == null ? 0.0 : Math.round(avg * 10) / 10.0);
        model.addAttribute("ratedCount", ticketService.countRated());
        model.addAttribute("satisfactionDist", ticketService.satisfactionDistribution());

        long totalComplaints = complaintService.countAll();
        long openComplaints = totalComplaints
                - complaintService.countByStatus(ComplaintStatus.RESOLVED)
                - complaintService.countByStatus(ComplaintStatus.CLOSED);
        long pendingReturns = returnRefundService.countReturns(ReturnStatus.PENDING);
        model.addAttribute("pendingReturns", pendingReturns);
        model.addAttribute("openComplaints", openComplaints);
        model.addAttribute("unreadMessages", chatService.unreadCount(me));
        model.addAttribute("recentTickets", ticketService.search(null, null, null, null,
                PageRequest.of(0, 8, Sort.by(Sort.Direction.DESC, "createdAt"))).getContent());

        model.addAttribute("successRate", ticketService.successRate());
        model.addAttribute("avgResolutionHours", ticketService.avgResolutionHours());
        model.addAttribute("staffPerf", ticketService.staffPerformance());
        model.addAttribute("staffSat", ticketService.staffSatisfaction());
        model.addAttribute("returnApproved", returnRefundService.countReturns(ReturnStatus.APPROVED));
        model.addAttribute("returnCompleted", returnRefundService.countReturns(ReturnStatus.COMPLETED));
        model.addAttribute("refundPending", returnRefundService.countRefunds(RefundStatus.PENDING));
        model.addAttribute("refundPaid", returnRefundService.countRefunds(RefundStatus.PAID));
        model.addAttribute("complaintTotal", totalComplaints);
        model.addAttribute("complaintEscalated", complaintService.countByStatus(ComplaintStatus.ESCALATED));
        return "cs/dashboard";
    }

    @GetMapping("/reports")
    public String previousReports() {
        return "redirect:/cs#thong-ke";
    }

    /** Giá trị lớn nhất trong biểu đồ - dùng để tính chiều cao cột (SpEL không hỗ trợ lambda). */
    private long maxOf(java.util.Map<String, Long> chart) {
        long max = 1;
        for (Long v : chart.values()) {
            if (v != null && v > max) {
                max = v;
            }
        }
        return max;
    }
}
