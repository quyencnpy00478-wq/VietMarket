package com.vietmarket.service;

import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Nghiệp vụ nhắn tin giữa người mua và người bán.
 * Mỗi cặp hai người chỉ có một Conversation (quy ước user1.id < user2.id).
 */
@Service
@RequiredArgsConstructor
public class MessageService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final NotificationService notificationService;

    /**
     * Mở (hoặc tạo mới) cuộc trò chuyện với người bán của một sản phẩm.
     */
    @Transactional
    public Conversation openWithSeller(User buyer, Long productId) {
        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Sản phẩm không tồn tại"));
        User seller = p.getSeller();

        if (seller.getId().equals(buyer.getId())) {
            throw new BusinessException("Bạn không thể tự nhắn tin cho chính mình");
        }
        return getOrCreate(buyer, seller, p);
    }

    /** Lấy cuộc trò chuyện giữa hai người, tạo mới nếu chưa có. */
    @Transactional
    public Conversation getOrCreate(User a, User b, Product product) {
        return conversationRepository.findBetween(a.getId(), b.getId())
                .orElseGet(() -> {
                    Conversation c = new Conversation();
                    // Quy ước id nhỏ hơn là user1 để unique constraint hoạt động
                    if (a.getId() < b.getId()) {
                        c.setUser1(a);
                        c.setUser2(b);
                    } else {
                        c.setUser1(b);
                        c.setUser2(a);
                    }
                    c.setProduct(product);
                    return conversationRepository.save(c);
                });
    }

    public Conversation findById(Long id) {
        return conversationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Cuộc trò chuyện không tồn tại"));
    }

    /** Chỉ hai người trong cuộc mới xem được. */
    public Conversation findForUser(Long id, User user) {
        Conversation c = findById(id);
        if (!c.getUser1().getId().equals(user.getId()) && !c.getUser2().getId().equals(user.getId())) {
            throw new ForbiddenException("Bạn không có quyền xem cuộc trò chuyện này");
        }
        return c;
    }

    public List<Conversation> ofUser(Long userId) {
        return conversationRepository.findAllOfUser(userId);
    }

    public List<Message> messagesOf(Long conversationId) {
        return messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
    }

    /**
     * Gửi tin nhắn.
     * Kiểm tra: nội dung không rỗng, người gửi thuộc cuộc trò chuyện.
     */
    @Transactional
    public Message send(Long conversationId, User sender, String content) {
        if (content == null || content.isBlank()) {
            throw new BusinessException("Nội dung tin nhắn không được để trống");
        }
        if (content.length() > 2000) {
            throw new BusinessException("Tin nhắn tối đa 2000 ký tự");
        }
        Conversation c = findForUser(conversationId, sender);

        Message m = new Message();
        m.setConversation(c);
        m.setSender(sender);
        m.setContent(content.trim());
        m.setRead(false);
        Message saved = messageRepository.save(m);

        c.setLastMessageAt(saved.getCreatedAt());
        conversationRepository.save(c);

        // Thông báo cho người nhận
        User receiver = c.otherUser(sender.getId());
        notificationService.push(receiver,
                "Tin nhắn mới từ " + sender.getFullName(),
                content.length() > 80 ? content.substring(0, 80) + "..." : content,
                "/messages/" + c.getId());

        return saved;
    }

    /** Đánh dấu đã đọc toàn bộ tin nhắn trong cuộc trò chuyện. */
    @Transactional
    public void markRead(Long conversationId, User user) {
        messageRepository.markRead(conversationId, user.getId());
    }

    public long unreadCount(Long userId) {
        return messageRepository.countAllUnread(userId);
    }

    public long unreadIn(Long conversationId, Long userId) {
        return messageRepository.countUnreadInConversation(conversationId, userId);
    }

    public Message lastMessage(Long conversationId) {
        return messageRepository.findFirstByConversationIdOrderByCreatedAtDesc(conversationId);
    }
}
