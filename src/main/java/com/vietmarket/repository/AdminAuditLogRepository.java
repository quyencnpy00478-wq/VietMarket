package com.vietmarket.repository;

import com.vietmarket.entity.AdminAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLog, Long> {

    List<AdminAuditLog> findTop10ByOrderByCreatedAtDesc();

    List<AdminAuditLog> findByTargetTypeAndTargetIdAndActionOrderByCreatedAtDescIdDesc(
            String targetType, String targetId, String action);

    Page<AdminAuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("""
            SELECT l FROM AdminAuditLog l
            WHERE (:q IS NULL OR :q = ''
                   OR LOWER(l.actorEmail) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(l.actorName) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(l.action) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(l.targetType) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(l.summary) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:targetType IS NULL OR :targetType = '' OR l.targetType = :targetType)
            ORDER BY l.createdAt DESC
            """)
    Page<AdminAuditLog> search(@Param("q") String q, @Param("targetType") String targetType, Pageable pageable);
}

