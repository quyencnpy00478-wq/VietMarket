package com.vietmarket.service;

import com.vietmarket.entity.AdminAuditLog;
import com.vietmarket.entity.User;
import com.vietmarket.repository.AdminAuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminAuditService {

    private final AdminAuditLogRepository auditLogRepository;

    public AdminAuditService(AdminAuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    /**
     * Records an administrative mutation for traceability inside the admin dashboard.
     */
    @Transactional
    public AdminAuditLog record(User actor, String action, String targetType, Object targetId, String summary) {
        AdminAuditLog log = new AdminAuditLog();
        if (actor != null) {
            log.setActorId(actor.getId());
            log.setActorEmail(actor.getEmail());
            log.setActorName(actor.getFullName());
        } else {
            log.setActorEmail("system");
            log.setActorName("Hệ thống");
        }
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId != null ? String.valueOf(targetId) : null);
        String normalizedSummary = (summary == null || summary.isBlank()) ? action : summary.trim();
        if (normalizedSummary.length() > 1000) {
            normalizedSummary = normalizedSummary.substring(0, 997) + "...";
        }
        log.setSummary(normalizedSummary);
        return auditLogRepository.save(log);
    }
}

