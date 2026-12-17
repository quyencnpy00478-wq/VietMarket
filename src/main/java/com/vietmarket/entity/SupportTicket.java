package com.vietmarket.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Bảng support_tickets: yêu cầu hỗ trợ khách hàng.
 * Mỗi ticket thuộc 1 khách hàng, 1 loại yêu cầu, có thể gắn với 1 đơn hàng.
 */
@Entity
@Table(name = "support_tickets", indexes = {
        @Index(name = "idx_ticket_customer", columnList = "customer_id"),
        @Index(name = "idx_ticket_status", columnList = "status"),
        @Index(name = "idx_ticket_assigned", columnList = "assigned_to")
})
@Getter
@Setter
@NoArgsConstructor
public class SupportTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Mã ticket hiển thị, ví dụ TK20261125A1B2. */
    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private TicketCategory category;

    @Column(nullable = false, length = 200)
    private String subject;

    @Column(columnDefinition = "TEXT")
    private String description;

    /** Đơn hàng liên quan (nếu có). */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "order_id")
    private Order order;

    /** Sản phẩm liên quan (nếu có). */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id")
    private Product product;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TicketPriority priority = TicketPriority.NORMAL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TicketStatus status = TicketStatus.NEW;

    /** Nhân viên CSKH đang phụ trách. */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "assigned_to")
    private User assignedTo;

    /** Hạn xử lý = thời điểm tạo + SLA theo mức ưu tiên. */
    @Column(name = "due_at")
    private LocalDateTime dueAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    /** Điểm hài lòng của khách (1-5 sao), null nếu chưa đánh giá. */
    @Column(name = "satisfaction_rating")
    private Integer satisfactionRating;

    @Column(name = "satisfaction_comment", length = 500)
    private String satisfactionComment;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Chuỗi sao hiển thị trên giao diện ("★★★★★"), rỗng nếu chưa đánh giá. */
    public String getStars() {
        if (satisfactionRating == null || satisfactionRating < 1) {
            return "";
        }
        int n = Math.min(5, satisfactionRating);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append('\u2605');
        }
        return sb.toString();
    }

    /** Đã đánh giá chất lượng CSKH chưa. */
    public boolean isRated() {
        return satisfactionRating != null;
    }

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
        if (this.dueAt == null && this.priority != null) {
            this.dueAt = this.createdAt.plusHours(this.priority.getSlaHours());
        }
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Ticket quá hạn: còn mở và đã vượt hạn xử lý.
     * Không tính ticket đã giải quyết/đóng.
     */
    public boolean isOverdue() {
        if (status == null || status.isFinished()) {
            return false;
        }
        return dueAt != null && LocalDateTime.now().isAfter(dueAt);
    }

    /** Thời gian xử lý (giờ) từ lúc tạo tới lúc giải quyết; null nếu chưa xong. */
    public Long getResolutionHours() {
        if (resolvedAt == null || createdAt == null) {
            return null;
        }
        return java.time.Duration.between(createdAt, resolvedAt).toHours();
    }
}
