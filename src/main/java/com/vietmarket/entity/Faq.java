package com.vietmarket.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Bảng faq: câu hỏi thường gặp.
 * CSKH được tạo/sửa câu trả lời mẫu; câu hỏi MỚI đề xuất cho Admin duyệt
 * được lưu với status = PROPOSED.
 */
@Entity
@Table(name = "faq", indexes = {
        @Index(name = "idx_faq_active", columnList = "active")
})
@Getter
@Setter
@NoArgsConstructor
public class Faq {

    public static final String STATUS_PUBLISHED = "PUBLISHED";
    public static final String STATUS_PROPOSED = "PROPOSED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 300)
    private String question;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String answer;

    @Column(length = 80)
    private String category;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    @Column(nullable = false)
    private boolean active = true;

    /** PUBLISHED = đã đăng, PROPOSED = CSKH đề xuất chờ Admin duyệt. */
    @Column(nullable = false, length = 20)
    private String status = STATUS_PUBLISHED;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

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
