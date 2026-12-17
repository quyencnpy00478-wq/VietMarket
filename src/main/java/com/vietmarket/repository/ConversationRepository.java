package com.vietmarket.repository;

import com.vietmarket.entity.Conversation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    /** Tìm cuộc trò chuyện giữa đúng hai người (không phân biệt thứ tự). */
    @Query("""
            SELECT c FROM Conversation c
            WHERE (c.user1.id = :a AND c.user2.id = :b)
               OR (c.user1.id = :b AND c.user2.id = :a)
            """)
    Optional<Conversation> findBetween(@Param("a") Long userA, @Param("b") Long userB);

    /** Danh sách hội thoại của một người, mới nhất lên đầu. */
    @Query("""
            SELECT c FROM Conversation c
            WHERE c.user1.id = :userId OR c.user2.id = :userId
            ORDER BY c.lastMessageAt DESC
            """)
    List<Conversation> findAllOfUser(@Param("userId") Long userId);

    /**
     * Dùng khi xóa sản phẩm: gỡ liên kết sản phẩm khỏi hội thoại (giữ lại tin nhắn).
     * Cột product_id cho phép NULL nên chỉ cần set về NULL, không xóa hội thoại.
     */
    @Modifying
    @Query("UPDATE Conversation c SET c.product = null WHERE c.product.id = :productId")
    int detachProduct(@Param("productId") Long productId);

    @Query("""
            SELECT c FROM Conversation c
            WHERE (:kw IS NULL OR :kw = ''
                   OR LOWER(c.user1.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(c.user1.email) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(c.user2.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(c.user2.email) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR (c.product IS NOT NULL AND LOWER(c.product.name) LIKE LOWER(CONCAT('%', :kw, '%'))))
            ORDER BY c.lastMessageAt DESC
            """)
    Page<Conversation> adminSearch(@Param("kw") String kw, Pageable pageable);
}
