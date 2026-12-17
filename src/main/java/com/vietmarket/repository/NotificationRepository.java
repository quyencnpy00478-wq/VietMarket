package com.vietmarket.repository;

import com.vietmarket.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop20ByUserIdOrderByCreatedAtDesc(Long userId);

    List<Notification> findTop8ByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    boolean existsByUserIdAndDedupeKey(Long userId, String dedupeKey);

    Optional<Notification> findByIdAndUserId(Long id, Long userId);

    long countByUserIdAndReadFalse(Long userId);

    @Modifying
    @Query("UPDATE Notification n SET n.read = true WHERE n.user.id = :userId")
    int markAllRead(@Param("userId") Long userId);

    @Query("""
            SELECT n FROM Notification n
            WHERE (:kw IS NULL OR :kw = ''
                   OR LOWER(n.title) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(COALESCE(n.content, '')) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(n.user.email) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(n.user.fullName) LIKE LOWER(CONCAT('%', :kw, '%')))
            ORDER BY n.createdAt DESC
            """)
    Page<Notification> adminSearch(@Param("kw") String kw, Pageable pageable);
}
