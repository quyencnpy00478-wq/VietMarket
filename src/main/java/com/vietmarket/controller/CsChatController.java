package com.vietmarket.controller;

import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.CsChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Chat trực tuyến của CSKH với người mua / người bán. */
@Controller
@RequestMapping("/cs/chat")
@RequiredArgsConstructor
public class CsChatController {

    private final CsChatService chatService;
    private final CurrentUser currentUser;

    /** Danh sách hội thoại + ô tìm người để nhắn. */
    @GetMapping
    public String inbox(@RequestParam(required = false) String q, Model model) {
        User me = currentUser.require();
        model.addAttribute("conversations", chatService.myConversations(me));
        model.addAttribute("contacts", chatService.contactable(q));
        model.addAttribute("q", q);
        model.addAttribute("unread", chatService.unreadCount(me));
        model.addAttribute("active", "chat");
        return "cs/chat/inbox";
    }

    /** Mở cuộc trò chuyện với một người dùng. */
    @PostMapping("/open")
    public String open(@RequestParam Long userId, RedirectAttributes ra) {
        try {
            Conversation c = chatService.openWith(currentUser.require(), userId);
            return "redirect:/cs/chat/" + c.getId();
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/cs/chat";
        }
    }

    /** Xem và gửi tin nhắn. */
    @GetMapping("/{id}")
    public String conversation(@PathVariable Long id, Model model) {
        User me = currentUser.require();
        Conversation c = chatService.findForStaff(id, me);
        chatService.markRead(id, me);
        model.addAttribute("conversation", c);
        model.addAttribute("other", c.otherUser(me.getId()));
        model.addAttribute("messages", chatService.messages(id));
        model.addAttribute("conversations", chatService.myConversations(me));
        model.addAttribute("active", "chat");
        return "cs/chat/conversation";
    }

    @PostMapping("/{id}/send")
    public String send(@PathVariable Long id,
                       @RequestParam String content,
                       RedirectAttributes ra) {
        try {
            chatService.send(id, currentUser.require(), content);
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/cs/chat/" + id;
    }
}
