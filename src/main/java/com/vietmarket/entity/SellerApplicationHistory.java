package com.vietmarket.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Lịch sử nộp, gửi lại và xét duyệt hồ sơ đăng ký người bán.
 */
@Entity
@Table(name = "seller_application_histories", indexes = {
        @Index(name = "idx_seller_app_hist_app", columnList = "application_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SellerApplicationHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private SellerApplication application;

    @Column(nullable = false, length = 30)
    private String action; // SUBMITTED, RESUBMITTED, APPROVED, REJECTED

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SellerApplicationStatus status;

    @Column(length = 1000)
    private String note;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id")
    private User actor;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public String getActionLabel() {
        return switch (action) {
            case "SUBMITTED" -> "Gửi hồ sơ";
            case "RESUBMITTED" -> "Chỉnh sửa & gửi lại";
            case "APPROVED" -> "Admin phê duyệt";
            case "REJECTED" -> "Admin từ chối";
            default -> action;
        };
    }
}

