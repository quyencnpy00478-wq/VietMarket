package com.vietmarket.controller;

import com.vietmarket.entity.Conversation;
import com.vietmarket.entity.Message;
import com.vietmarket.entity.User;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.MessageService;
import com.vietmarket.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Nhắn tin giữa người mua và người bán.
 */
@Controller
@RequiredArgsConstructor
public class MessageController {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter SHORT_DAY_FMT = DateTimeFormatter.ofPattern("dd/MM");

    private final MessageService messageService;
    private final NotificationService notificationService;
    private final CurrentUser currentUser;

    /** Danh sách hội thoại (màn hình danh sách trên mobile, split view trên desktop). */
    @GetMapping("/messages")
    public String list(Model model) {
        User me = currentUser.require();
        List<Conversation> conversations = messageService.ofUser(me.getId());
        populateSidebar(model, me, conversations, null);
        model.addAttribute("conversation", null);
        return "message/index";
    }

    /** Khung chat của một hội thoại. */
    @GetMapping("/messages/{id}")
    public String chat(@PathVariable Long id, Model model) {
        User me = currentUser.require();
        Conversation c = messageService.findForUser(id, me);
        messageService.markRead(id, me);

        List<Conversation> conversations = messageService.ofUser(me.getId());
        populateSidebar(model, me, conversations, c);
        model.addAttribute("conversation", c);
        model.addAttribute("other", c.otherUser(me.getId()));
        model.addAttribute("messages", messageService.messagesOf(id));
        return "message/index";
    }

    /** Bắt đầu trò chuyện với người bán của một sản phẩm (tái sử dụng hội thoại đã có nếu tồn tại). */
    @PostMapping("/messages/start")
    public String start(@RequestParam Long productId, RedirectAttributes ra) {
        try {
            User me = currentUser.require();
            Conversation c = messageService.openWithSeller(me, productId);
            return "redirect:/messages/" + c.getId();
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/product/" + productId;
        }
    }

    /** Gửi tin nhắn (form thường fallback khi không có JS). */
    @PostMapping("/messages/{id}/send")
    public String send(@PathVariable Long id,
                       @RequestParam String content,
                       RedirectAttributes ra) {
        try {
            messageService.send(id, currentUser.require(), content);
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/messages/" + id;
    }

    /** Gửi tin nhắn bằng AJAX (giữ bản nháp nếu thất bại, hiển thị trạng thái đang gửi). */
    @PostMapping("/messages/{id}/send-ajax")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> sendAjax(@PathVariable Long id,
                                                        @RequestParam(defaultValue = "") String content) {
        User me = currentUser.require();
        try {
            Message m = messageService.send(id, me, content);
            Map<String, Object> body = new HashMap<>();
            body.put("ok", true);
            body.put("id", m.getId());
            body.put("content", m.getContent());
            body.put("mine", true);
            body.put("sender", me.getFullName());
            body.put("timeLabel", formatTime(m.getCreatedAt()));
            body.put("dateLabel", formatDateLabel(m.getCreatedAt()));
            body.put("isoDate", m.getCreatedAt().toLocalDate().toString());
            return ResponseEntity.ok(body);
        } catch (BusinessException ex) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "message", ex.getMessage()));
        }
    }

    /** Lấy tin nhắn mới và cập nhật trạng thái đã đọc cho hội thoại đang mở. */
    @GetMapping("/messages/{id}/poll")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> poll(@PathVariable Long id,
                                                    @RequestParam(defaultValue = "0") Long afterId,
                                                    @RequestParam(defaultValue = "true") boolean markRead) {
        User me = currentUser.require();
        messageService.findForUser(id, me);

        var all = messageService.messagesOf(id);
        var fresh = all.stream().filter(m -> m.getId() > afterId).toList();
        boolean hasIncoming = fresh.stream().anyMatch(m -> !m.getSender().getId().equals(me.getId()));
        if (markRead && hasIncoming) {
            messageService.markRead(id, me);
        }

        List<Conversation> conversations = messageService.ofUser(me.getId());
        List<Map<String, Object>> msgList = fresh.stream().map(m -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", m.getId());
            item.put("content", m.getContent());
            item.put("mine", m.getSender().getId().equals(me.getId()));
            item.put("sender", m.getSender().getFullName());
            item.put("timeLabel", formatTime(m.getCreatedAt()));
            item.put("dateLabel", formatDateLabel(m.getCreatedAt()));
            item.put("isoDate", m.getCreatedAt().toLocalDate().toString());
            return item;
        }).toList();

        Map<String, Object> body = new HashMap<>();
        body.put("ok", true);
        body.put("count", msgList.size());
        body.put("messages", msgList);
        body.put("totalUnread", messageService.unreadCount(me.getId()));
        body.put("conversations", buildSidebarSummary(conversations, me.getId()));
        return ResponseEntity.ok(body);
    }

    /** Cập nhật tự động danh sách hội thoại và số tin chưa đọc. */
    @GetMapping("/messages/conversations-poll")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> pollConversations() {
        User me = currentUser.require();
        List<Conversation> conversations = messageService.ofUser(me.getId());
        return ResponseEntity.ok(Map.of(
                "ok", true,
                "totalUnread", messageService.unreadCount(me.getId()),
                "conversations", buildSidebarSummary(conversations, me.getId())
        ));
    }

    private void populateSidebar(Model model, User me, List<Conversation> conversations, Conversation active) {
        model.addAttribute("conversations", conversations);
        model.addAttribute("me", me);
        model.addAttribute("activeConversation", active);
        model.addAttribute("unreadMessages", messageService.unreadCount(me.getId()));
        model.addAttribute("unreadNotifications", notificationService.unreadCount(me.getId()));

        Map<Long, String> lastMessages = new HashMap<>();
        Map<Long, String> lastTimes = new HashMap<>();
        Map<Long, Long> unreadMap = new HashMap<>();

        for (Conversation c : conversations) {
            Message last = messageService.lastMessage(c.getId());
            lastMessages.put(c.getId(), last == null ? "Chưa có tin nhắn" : last.getContent());
            LocalDateTime ts = last != null ? last.getCreatedAt() : c.getLastMessageAt();
            lastTimes.put(c.getId(), formatSidebarTime(ts));
            unreadMap.put(c.getId(), messageService.unreadIn(c.getId(), me.getId()));
        }

        model.addAttribute("lastMessages", lastMessages);
        model.addAttribute("lastTimes", lastTimes);
        model.addAttribute("unreadMap", unreadMap);
    }

    private List<Map<String, Object>> buildSidebarSummary(List<Conversation> conversations, Long userId) {
        return conversations.stream().map(c -> {
            Message last = messageService.lastMessage(c.getId());
            LocalDateTime ts = last != null ? last.getCreatedAt() : c.getLastMessageAt();
            Map<String, Object> item = new HashMap<>();
            item.put("id", c.getId());
            item.put("lastMessage", last == null ? "Chưa có tin nhắn" : last.getContent());
            item.put("lastTime", formatSidebarTime(ts));
            item.put("unread", messageService.unreadIn(c.getId(), userId));
            return item;
        }).toList();
    }

    private String formatTime(LocalDateTime dt) {
        return dt == null ? "" : dt.format(TIME_FMT);
    }

    private String formatDateLabel(LocalDateTime dt) {
        if (dt == null) return "";
        LocalDate d = dt.toLocalDate();
        LocalDate today = LocalDate.now();
        if (d.equals(today)) return "Hôm nay";
        if (d.equals(today.minusDays(1))) return "Hôm qua";
        return d.format(DAY_FMT);
    }

    private String formatSidebarTime(LocalDateTime dt) {
        if (dt == null) return "";
        if (dt.toLocalDate().equals(LocalDate.now())) {
            return dt.format(TIME_FMT);
        }
        return dt.format(SHORT_DAY_FMT);
    }
}
