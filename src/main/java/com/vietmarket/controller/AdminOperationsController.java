package com.vietmarket.controller;

import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.*;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Điều hành vận hành toàn sàn cho Quản trị viên:
 * Đơn hàng, Giao dịch trao đổi, Hội thoại & Tin nhắn, Đánh giá, Thông báo,
 * Yêu thích & Sổ địa chỉ, Nhật ký thao tác quản trị.
 */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminOperationsController {

    private final OrderService orderService;
    private final ExchangeService exchangeService;
    private final NotificationService notificationService;
    private final AdminAuditService adminAuditService;
    private final OrderRepository orderRepository;
    private final com.vietmarket.repository.AdminAuditLogRepository orderAuditLogs;
    private final ExchangeRequestRepository exchangeRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final ReviewRepository reviewRepository;
    private final NotificationRepository notificationRepository;
    private final FavoriteRepository favoriteRepository;
    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final AdminAuditLogRepository auditLogRepository;
    private final CurrentUser currentUser;

    // ==================== ĐƠN HÀNG & VẬN CHUYỂN / THANH TOÁN MÔ PHỎNG ====================

    @GetMapping("/orders")
    public String orders(@RequestParam(required = false) String q,
                         @RequestParam(required = false) String status,
                         @RequestParam(defaultValue = "0") int page,
                         Model model) {
        OrderStatus parsedStatus = parseEnum(status, OrderStatus.class);
        var result = orderRepository.adminSearch(blankToNull(q), parsedStatus, PageRequest.of(Math.max(page, 0), 15));
        model.addAttribute("page", result);
        model.addAttribute("orders", result.getContent());
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("q", q == null ? "" : q.trim());
        model.addAttribute("selectedStatus", parsedStatus != null ? parsedStatus.name() : "");
        return "admin/orders";
    }

    @GetMapping("/orders/{id}")
    public String orderDetail(@PathVariable Long id, Model model) {
        Order order = orderService.findById(id);
        model.addAttribute("order", order);
        model.addAttribute("statusHistory", orderAuditLogs.findByTargetTypeAndTargetIdAndActionOrderByCreatedAtDescIdDesc(
                "ORDER", id.toString(), "UPDATE_ORDER_STATUS"));
        model.addAttribute("statuses", OrderStatus.values());
        return "admin/order-detail";
    }

    @PostMapping("/orders/{id}/status")
    public String changeOrderStatus(@PathVariable Long id,
                                    @RequestParam String status,
                                    @RequestParam(required = false) String redirectTo,
                                    RedirectAttributes ra) {
        try {
            OrderStatus nextStatus = OrderStatus.valueOf(status.trim().toUpperCase());
            Order order = orderService.findById(id);
            orderService.changeStatus(id, nextStatus, currentUser.require());
            ra.addFlashAttribute("successMessage", "Đã cập nhật trạng thái đơn " + order.getCode() + ".");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (IllegalArgumentException ex) {
            ra.addFlashAttribute("errorMessage", "Trạng thái đơn hàng không hợp lệ.");
        }
        return "redirect:" + safeRedirect(redirectTo, "/admin/orders/" + id);
    }

    // ==================== GIAO DỊCH TRAO ĐỔI ====================

    @GetMapping("/exchanges")
    public String exchanges(@RequestParam(required = false) String q,
                            @RequestParam(required = false) String status,
                            @RequestParam(defaultValue = "0") int page,
                            Model model) {
        ExchangeStatus parsedStatus = parseEnum(status, ExchangeStatus.class);
        var result = exchangeRepository.adminSearch(blankToNull(q), parsedStatus, PageRequest.of(Math.max(page, 0), 15));
        model.addAttribute("page", result);
        model.addAttribute("requests", result.getContent());
        model.addAttribute("exchanges", result.getContent());
        model.addAttribute("statuses", ExchangeStatus.values());
        model.addAttribute("q", q == null ? "" : q.trim());
        model.addAttribute("selectedStatus", parsedStatus != null ? parsedStatus.name() : "");
        return "admin/exchanges";
    }

    @GetMapping("/exchanges/{id}")
    public String exchangeDetail(@PathVariable Long id, Model model) {
        ExchangeRequest req = exchangeService.findById(id);
        model.addAttribute("ex", req);
        return "admin/exchange-detail";
    }

    @PostMapping("/exchanges/{id}/cancel")
    public String cancelExchange(@PathVariable Long id,
                                 @RequestParam(required = false) String reason,
                                 @RequestParam(required = false) String redirectTo,
                                 RedirectAttributes ra) {
        try {
            ExchangeRequest req = exchangeService.findById(id);
            exchangeService.cancel(id, currentUser.require());
            String note = (reason == null || reason.isBlank()) ? "Quản trị viên hủy giao dịch" : reason.trim();
            adminAuditService.record(currentUser.require(), "CANCEL_EXCHANGE", "EXCHANGE", id,
                    "Hủy giao dịch trao đổi " + req.getCode() + " (" + note + ")");
            ra.addFlashAttribute("successMessage", "Đã hủy giao dịch trao đổi " + req.getCode() + " và mở khóa sản phẩm.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:" + safeRedirect(redirectTo, "/admin/exchanges/" + id);
    }

    // ==================== HỘI THOẠI & KIỂM DUYỆT TIN NHẮN ====================

    @GetMapping("/conversations")
    public String conversations(@RequestParam(required = false) String q,
                                @RequestParam(defaultValue = "0") int page,
                                Model model) {
        var result = conversationRepository.adminSearch(blankToNull(q), PageRequest.of(Math.max(page, 0), 15));
        Map<Long, Long> messageCounts = new LinkedHashMap<>();
        for (Conversation c : result.getContent()) {
            messageCounts.put(c.getId(), messageRepository.countByConversationId(c.getId()));
        }
        model.addAttribute("page", result);
        model.addAttribute("conversations", result.getContent());
        model.addAttribute("messageCounts", messageCounts);
        model.addAttribute("q", q == null ? "" : q.trim());
        return "admin/conversations";
    }

    @GetMapping("/conversations/{id}")
    public String conversationDetail(@PathVariable Long id, Model model) {
        Conversation conv = conversationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hội thoại #" + id));
        List<Message> messages = messageRepository.findByConversationIdOrderByCreatedAtAsc(id);
        model.addAttribute("conv", conv);
        model.addAttribute("messages", messages);
        return "admin/conversation-detail";
    }

    @PostMapping("/conversations/{convId}/messages/{msgId}/hide")
    public String hideMessage(@PathVariable Long convId,
                              @PathVariable Long msgId,
                              RedirectAttributes ra) {
        Message msg = messageRepository.findById(msgId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tin nhắn #" + msgId));
        if (!msg.getConversation().getId().equals(convId)) {
            throw new BusinessException("Tin nhắn không thuộc hội thoại này");
        }
        msg.setContent("[Tin nhắn đã bị quản trị viên ẩn]");
        messageRepository.save(msg);
        adminAuditService.record(currentUser.require(), "HIDE_MESSAGE", "MESSAGE", msgId,
                "Ẩn tin nhắn #" + msgId + " trong hội thoại #" + convId + " (người gửi: " + msg.getSender().getEmail() + ")");
        ra.addFlashAttribute("successMessage", "Đã ẩn nội dung tin nhắn vi phạm.");
        return "redirect:/admin/conversations/" + convId;
    }

    // ==================== ĐÁNH GIÁ ====================

    @GetMapping("/reviews")
    public String reviews(@RequestParam(required = false) String q,
                          @RequestParam(required = false) Integer rating,
                          @RequestParam(defaultValue = "0") int page,
                          Model model) {
        var result = reviewRepository.adminSearch(blankToNull(q), rating, PageRequest.of(Math.max(page, 0), 15));
        model.addAttribute("page", result);
        model.addAttribute("reviews", result.getContent());
        model.addAttribute("q", q == null ? "" : q.trim());
        model.addAttribute("selectedRating", rating);
        return "admin/reviews";
    }

    @PostMapping("/reviews/{id}/delete")
    public String deleteReview(@PathVariable Long id, RedirectAttributes ra) {
        reviewRepository.findById(id).ifPresent(r -> {
            reviewRepository.delete(r);
            adminAuditService.record(currentUser.require(), "DELETE_REVIEW", "REVIEW", id,
                    "Xóa đánh giá #" + id + " (" + r.getRating() + " sao) của " + r.getReviewer().getEmail());
        });
        ra.addFlashAttribute("successMessage", "Đã xóa đánh giá vi phạm.");
        return "redirect:/admin/reviews";
    }

    // ==================== THÔNG BÁO HỆ THỐNG ====================

    @GetMapping("/notifications")
    public String notifications(@RequestParam(required = false) String q,
                                @RequestParam(defaultValue = "0") int page,
                                Model model) {
        var result = notificationRepository.adminSearch(blankToNull(q), PageRequest.of(Math.max(page, 0), 15));
        model.addAttribute("page", result);
        model.addAttribute("notifications", result.getContent());
        model.addAttribute("q", q == null ? "" : q.trim());
        return "admin/notifications";
    }

    @PostMapping("/notifications/send")
    public String sendNotification(@RequestParam String targetEmail,
                                   @RequestParam String title,
                                   @RequestParam(required = false) String content,
                                   @RequestParam(required = false) String link,
                                   RedirectAttributes ra) {
        String cleanTitle = title == null ? "" : title.trim();
        if (cleanTitle.length() < 3) {
            ra.addFlashAttribute("errorMessage", "Tiêu đề thông báo phải có ít nhất 3 ký tự.");
            return "redirect:/admin/notifications";
        }
        String cleanLink = (link == null || link.isBlank()) ? "/" : link.trim();
        String target = targetEmail == null ? "" : targetEmail.trim();
        User admin = currentUser.require();

        if ("ALL".equalsIgnoreCase(target)) {
            List<User> allUsers = userRepository.findAll();
            int count = 0;
            for (User u : allUsers) {
                if (u.isEnabled()) {
                    notificationService.push(u, cleanTitle, content, cleanLink);
                    count++;
                }
            }
            adminAuditService.record(admin, "BROADCAST_NOTIFICATION", "NOTIFICATION", "ALL",
                    "Gửi thông báo \"" + cleanTitle + "\" tới " + count + " tài khoản đang hoạt động");
            ra.addFlashAttribute("successMessage", "Đã gửi thông báo hệ thống tới " + count + " tài khoản.");
        } else {
            User recipient = userRepository.findByEmail(target.toLowerCase()).orElse(null);
            if (recipient == null) {
                ra.addFlashAttribute("errorMessage", "Không tìm thấy tài khoản với email: " + target);
                return "redirect:/admin/notifications";
            }
            notificationService.push(recipient, cleanTitle, content, cleanLink);
            adminAuditService.record(admin, "SEND_NOTIFICATION", "NOTIFICATION", recipient.getId(),
                    "Gửi thông báo \"" + cleanTitle + "\" tới " + recipient.getEmail());
            ra.addFlashAttribute("successMessage", "Đã gửi thông báo tới " + recipient.getEmail() + ".");
        }
        return "redirect:/admin/notifications";
    }

    @PostMapping("/notifications/{id}/delete")
    public String deleteNotification(@PathVariable Long id, RedirectAttributes ra) {
        notificationRepository.findById(id).ifPresent(n -> {
            notificationRepository.delete(n);
            adminAuditService.record(currentUser.require(), "DELETE_NOTIFICATION", "NOTIFICATION", id,
                    "Xóa thông báo #" + id + " (" + n.getTitle() + ")");
        });
        ra.addFlashAttribute("successMessage", "Đã xóa thông báo.");
        return "redirect:/admin/notifications";
    }

    // ==================== YÊU THÍCH & SỔ ĐỊA CHỈ ====================

    @GetMapping("/engagement")
    public String engagement(@RequestParam(required = false) String q,
                             @RequestParam(defaultValue = "favorites") String tab,
                             @RequestParam(defaultValue = "0") int page,
                             Model model) {
        String kw = blankToNull(q);
        var favorites = favoriteRepository.adminSearch(kw, PageRequest.of(Math.max(page, 0), 15));
        var addresses = addressRepository.adminSearch(kw, PageRequest.of(Math.max(page, 0), 15));
        model.addAttribute("favoritesPage", favorites);
        model.addAttribute("addressesPage", addresses);
        model.addAttribute("favorites", favorites.getContent());
        model.addAttribute("addresses", addresses.getContent());
        model.addAttribute("favoriteTotal", favoriteRepository.count());
        model.addAttribute("addressTotal", addressRepository.count());
        model.addAttribute("tab", tab);
        model.addAttribute("q", q == null ? "" : q.trim());
        return "admin/engagement";
    }

    @PostMapping("/engagement/favorites/{id}/delete")
    public String deleteFavorite(@PathVariable Long id, RedirectAttributes ra) {
        favoriteRepository.findById(id).ifPresent(f -> {
            favoriteRepository.delete(f);
            adminAuditService.record(currentUser.require(), "DELETE_FAVORITE", "FAVORITE", id,
                    "Xóa lượt yêu thích #" + id + " của " + f.getUser().getEmail());
        });
        ra.addFlashAttribute("successMessage", "Đã xóa bản ghi yêu thích.");
        return "redirect:/admin/engagement?tab=favorites";
    }

    @PostMapping("/engagement/addresses/{id}/delete")
    public String deleteAddress(@PathVariable Long id, RedirectAttributes ra) {
        addressRepository.findById(id).ifPresent(a -> {
            addressRepository.delete(a);
            adminAuditService.record(currentUser.require(), "DELETE_ADDRESS", "ADDRESS", id,
                    "Xóa địa chỉ #" + id + " của " + a.getUser().getEmail());
        });
        ra.addFlashAttribute("successMessage", "Đã xóa địa chỉ.");
        return "redirect:/admin/engagement?tab=addresses";
    }

    // ==================== NHẬT KÝ QUẢN TRỊ ====================

    @GetMapping("/audit-logs")
    public String auditLogs(@RequestParam(required = false) String q,
                            @RequestParam(required = false) String targetType,
                            @RequestParam(defaultValue = "0") int page,
                            Model model) {
        var result = auditLogRepository.search(blankToNull(q), blankToNull(targetType),
                PageRequest.of(Math.max(page, 0), 20));
        model.addAttribute("page", result);
        model.addAttribute("logs", result.getContent());
        model.addAttribute("q", q == null ? "" : q.trim());
        model.addAttribute("selectedTargetType", targetType == null ? "" : targetType.trim());
        return "admin/audit-logs";
    }

    private String blankToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }

    private String safeRedirect(String redirectTo, String fallback) {
        if (redirectTo != null && redirectTo.startsWith("/admin")) {
            return redirectTo;
        }
        return fallback;
    }

    private <E extends Enum<E>> E parseEnum(String raw, Class<E> enumClass) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(enumClass, raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}

