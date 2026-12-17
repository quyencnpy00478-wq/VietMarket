package com.vietmarket.service;

import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Chat trực tuyến cho nhân viên CSKH.
 *
 * TÁI SỬ DỤNG nguyên bảng conversations + messages hiện có:
 * nhân viên CSKH là một User bình thường trong hệ thống, nên cuộc trò chuyện
 * giữa CSKH và người mua/người bán chính là một Conversation chuẩn -
 * nhờ vậy lịch sử, trạng thái đã đọc và thông báo đều hoạt động sẵn.
 */
@Service
@RequiredArgsConstructor
public class CsChatService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    /** Mở cuộc trò chuyện giữa nhân viên CSKH và một người dùng bất kỳ. */
    @Transactional
    public Conversation openWith(User staff, Long targetUserId) {
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng cần liên hệ"));
        if (target.getId().equals(staff.getId())) {
            throw new BusinessException("Không thể tự nhắn tin cho chính mình");
        }
        return conversationRepository.findBetween(staff.getId(), target.getId())
                .orElseGet(() -> {
                    Conversation c = new Conversation();
                    if (staff.getId() < target.getId()) {
                        c.setUser1(staff);
                        c.setUser2(target);
                    } else {
                        c.setUser1(target);
                        c.setUser2(staff);
                    }
                    return conversationRepository.save(c);
                });
    }

    /** Danh sách hội thoại của nhân viên CSKH. */
    public List<Conversation> myConversations(User staff) {
        return conversationRepository.findAllOfUser(staff.getId());
    }

    /** Chỉ người trong cuộc mới xem được. */
    public Conversation findForStaff(Long id, User staff) {
        Conversation c = conversationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Cuộc trò chuyện không tồn tại"));
        if (!c.getUser1().getId().equals(staff.getId()) && !c.getUser2().getId().equals(staff.getId())) {
            throw new ForbiddenException("Bạn không có quyền xem cuộc trò chuyện này");
        }
        return c;
    }

    public List<Message> messages(Long conversationId) {
        return messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
    }

    /** Gửi tin nhắn (kèm thông báo cho người nhận). */
    @Transactional
    public Message send(Long conversationId, User staff, String content) {
        if (content == null || content.isBlank()) {
            throw new BusinessException("Nội dung tin nhắn không được để trống");
        }
        if (content.length() > 2000) {
            throw new BusinessException("Tin nhắn tối đa 2000 ký tự");
        }
        Conversation c = findForStaff(conversationId, staff);
        Message m = new Message();
        m.setConversation(c);
        m.setSender(staff);
        m.setContent(content.trim());
        m.setRead(false);
        Message saved = messageRepository.save(m);

        c.setLastMessageAt(saved.getCreatedAt());
        conversationRepository.save(c);

        User receiver = c.otherUser(staff.getId());
        notificationService.push(receiver,
                "Tin nhắn từ nhân viên hỗ trợ " + staff.getFullName(),
                content.length() > 80 ? content.substring(0, 80) + "..." : content,
                "/messages/" + c.getId());
        return saved;
    }

    /**
     * Gửi tin nhắn với người nhận chỉ định.
     *
     * BỔ SUNG: {@link #send(Long, User, String)} cũ luôn lấy "người còn lại" của
     * cuộc trò chuyện làm người nhận — đúng khi người gửi là nhân viên CSKH.
     * Nhưng khi CHÍNH KHÁCH HÀNG gửi (cổng tự phục vụ), "người còn lại" mới là
     * nhân viên, nên cần truyền người nhận tường minh để thông báo đi đúng chỗ.
     */
    @Transactional
    public Message send(Long conversationId, User sender, String content, User receiver) {
        if (content == null || content.isBlank()) {
            throw new BusinessException("Nội dung tin nhắn không được để trống");
        }
        if (content.length() > 2000) {
            throw new BusinessException("Tin nhắn tối đa 2000 ký tự");
        }
        Conversation c = findForStaff(conversationId, sender);
        Message m = new Message();
        m.setConversation(c);
        m.setSender(sender);
        m.setContent(content.trim());
        m.setRead(false);
        Message saved = messageRepository.save(m);

        c.setLastMessageAt(saved.getCreatedAt());
        conversationRepository.save(c);

        if (receiver != null) {
            notificationService.push(receiver,
                    "Tin nhắn từ " + sender.getFullName(),
                    content.length() > 80 ? content.substring(0, 80) + "..." : content,
                    "/cs/chat/" + c.getId());
        }
        return saved;
    }

    /** Đánh dấu đã đọc. */
    @Transactional
    public void markRead(Long conversationId, User staff) {
        findForStaff(conversationId, staff);
        messageRepository.markRead(conversationId, staff.getId());
    }

    public long unreadCount(User staff) {
        return messageRepository.countAllUnread(staff.getId());
    }

    public long unreadIn(Long conversationId, Long staffId) {
        return messageRepository.countUnreadInConversation(conversationId, staffId);
    }

    public Message lastMessage(Long conversationId) {
        return messageRepository.findFirstByConversationIdOrderByCreatedAtDesc(conversationId);
    }

    /**
     * Danh sách người có thể liên hệ: khách hàng và người bán.
     * Dùng cho ô tìm kiếm "nhắn tin cho ai".
     */
    public List<User> contactable(String kw) {
        List<User> result = new ArrayList<>();
        result.addAll(userRepository.findByRoleName("USER"));
        result.addAll(userRepository.findByRoleName("SELLER"));
        if (kw != null && !kw.isBlank()) {
            String k = kw.trim().toLowerCase();
            result.removeIf(u -> !(u.getFullName() != null && u.getFullName().toLowerCase().contains(k))
                    && !(u.getEmail() != null && u.getEmail().toLowerCase().contains(k)));
        }
        return result;
    }
}
