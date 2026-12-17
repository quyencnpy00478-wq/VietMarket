package com.vietmarket.service;

import com.vietmarket.entity.ComplaintStatus;
import com.vietmarket.entity.ExchangeStatus;
import com.vietmarket.entity.Faq;
import com.vietmarket.entity.OrderStatus;
import com.vietmarket.entity.PickupStatus;
import com.vietmarket.entity.ProductStatus;
import com.vietmarket.entity.ReturnStatus;
import com.vietmarket.entity.SellerApplicationStatus;
import com.vietmarket.entity.TicketStatus;
import com.vietmarket.repository.ComplaintRepository;
import com.vietmarket.repository.ExchangeRequestRepository;
import com.vietmarket.repository.FaqRepository;
import com.vietmarket.repository.OrderRepository;
import com.vietmarket.repository.ProductReportRepository;
import com.vietmarket.repository.ProductRepository;
import com.vietmarket.repository.ReturnRequestRepository;
import com.vietmarket.repository.SellerApplicationRepository;
import com.vietmarket.repository.SupportTicketRepository;
import com.vietmarket.repository.UserRepository;
import com.vietmarket.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequestScope
@RequiredArgsConstructor
public class WorkBadges {
    private static final List<TicketStatus> ACTIVE_TICKETS = List.of(
            TicketStatus.NEW, TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS);
    private static final List<ComplaintStatus> ACTIVE_COMPLAINTS = List.of(
            ComplaintStatus.NEW, ComplaintStatus.COLLECTING, ComplaintStatus.PROCESSING, ComplaintStatus.PROPOSED);
    private static final List<ReturnStatus> ACTIVE_RETURNS = List.of(
            ReturnStatus.PENDING, ReturnStatus.RECEIVED, ReturnStatus.APPROVED, ReturnStatus.RETURNING);

    private final CurrentUser currentUser;
    private final NotificationService notifications;
    private final MessageService messages;
    private final UserRepository users;
    private final SellerApplicationRepository sellerApplications;
    private final ProductRepository products;
    private final ProductReportRepository reports;
    private final SupportTicketRepository tickets;
    private final ComplaintRepository complaints;
    private final ReturnRequestRepository returns;
    private final FaqRepository faqs;
    private final OrderRepository orders;
    private final ExchangeRequestRepository exchanges;

    private Map<String, Long> counts;

    public Map<String, Long> counts() {
        if (counts != null) {
            return counts;
        }
        var user = currentUser.get();
        if (user == null) {
            counts = Map.of();
            return counts;
        }
        var result = new HashMap<String, Long>();
        long userId = user.getId();
        result.put("notifications", notifications.unreadCount(userId));
        result.put("messages", messages.unreadCount(userId));

        if (user.isCustomerService()) {
            long ticketCount = user.isAdmin()
                    ? tickets.countByStatusIn(ACTIVE_TICKETS)
                    : tickets.countByAssignedToIsNullAndStatus(TicketStatus.NEW)
                        + tickets.countByAssignedToIdAndStatusIn(userId, ACTIVE_TICKETS);
            long complaintCount = complaints.countByStatusIn(ACTIVE_COMPLAINTS);
            long returnCount = returns.countByStatusIn(ACTIVE_RETURNS);
            result.put("csTickets", ticketCount);
            result.put("csComplaints", complaintCount);
            result.put("csReturns", returnCount);
            result.put("csTotal", ticketCount + complaintCount + returnCount);
        }
        if (user.isAdmin()) {
            long applications = sellerApplications.countByStatus(SellerApplicationStatus.PENDING);
            long pendingProducts = products.countByStatus(ProductStatus.PENDING);
            long openReports = reports.countByResolvedAtIsNull();
            long escalatedTickets = tickets.countByStatus(TicketStatus.ESCALATED);
            long escalatedComplaints = complaints.countByStatus(ComplaintStatus.ESCALATED);
            long pendingFaq = faqs.countByActiveTrueAndStatus(Faq.STATUS_PROPOSED);
            result.put("adminApplications", applications);
            result.put("adminUsersTotal", applications);
            result.put("adminProducts", pendingProducts);
            result.put("adminReports", openReports);
            result.put("adminCatalogTotal", pendingProducts + openReports);
            result.put("adminTickets", escalatedTickets);
            result.put("adminComplaints", escalatedComplaints);
            result.put("adminSupportTotal", escalatedTickets + escalatedComplaints);
            result.put("adminFaq", pendingFaq);
            result.put("adminTransactionsTotal", pendingFaq);
            result.put("adminTotal", applications + pendingProducts + openReports
                    + escalatedTickets + escalatedComplaints + pendingFaq);
        }
        if (user.getRole() != null && "CUSTOMER".equals(user.getRole().getName())) {
            result.put("buyerOrders", orders.countByBuyerIdAndStatus(userId, OrderStatus.DELIVERED)
                    + returns.countByCustomerIdAndPickupStatus(userId, PickupStatus.WAITING_BOOKING));
            if (user.isSeller()) {
                long sellerOrders = orders.countBySellerIdAndStatusIn(userId,
                        List.of(OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.SHIPPING));
                long sellerExchanges = exchanges.countByOwnerIdAndStatusIn(userId,
                        List.of(ExchangeStatus.PENDING, ExchangeStatus.NEGOTIATING));
                sellerOrders += returns.countBySellerIdAndPickupStatus(userId, PickupStatus.COLLECTED);
                result.put("sellerOrders", sellerOrders);
                result.put("sellerExchanges", sellerExchanges);
                result.put("sellerTotal", sellerOrders + sellerExchanges);
            }
        }
        counts = Map.copyOf(result);
        return counts;
    }
}

