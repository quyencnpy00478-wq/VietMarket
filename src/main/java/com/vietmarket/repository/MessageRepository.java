package com.vietmarket.repository;

import com.vietmarket.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {

    List<Message> findByConversationIdOrderByCreatedAtAsc(Long conversationId);

    Message findFirstByConversationIdOrderByCreatedAtDesc(Long conversationId);

    /** Đếm tin chưa đọc gửi ĐẾN một người (không tính tin của chính họ). */
    @Query("""
            SELECT COUNT(m) FROM Message m
            WHERE m.conversation.id = :conversationId
              AND m.sender.id <> :userId
              AND m.read = false
            """)
    long countUnreadInConversation(@Param("conversationId") Long conversationId, @Param("userId") Long userId);

    /** Tổng số tin chưa đọc của một người trên mọi hội thoại. */
    @Query("""
            SELECT COUNT(m) FROM Message m
            WHERE (m.conversation.user1.id = :userId OR m.conversation.user2.id = :userId)
              AND m.sender.id <> :userId
              AND m.read = false
            """)
    long countAllUnread(@Param("userId") Long userId);

    /** Đánh dấu đã đọc toàn bộ tin trong hội thoại mà người này nhận. */
    @Modifying
    @Query("""
            UPDATE Message m SET m.read = true
            WHERE m.conversation.id = :conversationId AND m.sender.id <> :userId
            """)
    int markRead(@Param("conversationId") Long conversationId, @Param("userId") Long userId);

    long countByConversationId(Long conversationId);
}
