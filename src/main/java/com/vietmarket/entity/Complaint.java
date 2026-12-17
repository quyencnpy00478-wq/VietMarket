package com.vietmarket.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Bảng complaints: khiếu nại / tranh chấp giữa người mua và người bán.
 * Lưu ý kiến của cả hai bên, bằng chứng và lịch sử giải quyết.
 */
@Entity
@Table(name = "complaints", indexes = {
        @Index(name = "idx_complaint_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
public class Complaint {

    public static final String TYPE_SELLER = "SELLER";
    public static final String TYPE_BUYER = "BUYER";
    public static final String TYPE_PRODUCT = "PRODUCT";
    public static final String TYPE_PAYMENT = "PAYMENT";
    public static final String TYPE_OTHER = "OTHER";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    /** Người đứng ra khiếu nại. */
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "complainant_id", nullable = false)
    private User complainant;

    /** Bên bị khiếu nại. */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "accused_id")
    private User accused;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "order_id")
    private Order order;

    @Column(nullable = false, length = 40)
    private String type = TYPE_OTHER;

    @Column(nullable = false, length = 200)
    private String subject;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "evidence_url", length = 500)
    private String evidenceUrl;

    /** Ý kiến của bên khiếu nại. */
    @Column(name = "complainant_statement", columnDefinition = "TEXT")
    private String complainantStatement;

    /** Ý kiến của bên bị khiếu nại (ghi nhận khi liên hệ). */
    @Column(name = "accused_statement", columnDefinition = "TEXT")
    private String accusedStatement;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ComplaintStatus status = ComplaintStatus.NEW;

    @Column(length = 1000)
    private String resolution;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "handled_by")
    private User handledBy;

    /** Admin nhận chuyển cấp khi vượt quyền hạn CSKH. */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "escalated_to")
    private User escalatedTo;

    @Column(name = "escalated_at")
    private LocalDateTime escalatedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
