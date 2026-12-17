package com.vietmarket.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Bảng ticket_history: lịch sử xử lý ticket.
 * MỌI thay đổi trạng thái / phân công đều phải ghi vào bảng này.
 */
@Entity
@Table(name = "ticket_history", indexes = {
        @Index(name = "idx_thist_ticket", columnList = "ticket_id")
})
@Getter
@Setter
@NoArgsConstructor
public class TicketHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private SupportTicket ticket;

    /** Người thao tác (có thể null nếu do hệ thống). */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "actor_id")
    private User actor;

    /** Loại thao tác: CREATED, ASSIGNED, STATUS_CHANGED, NOTE_ADDED, ESCALATED... */
    @Column(nullable = false, length = 60)
    private String action;

    @Column(name = "from_value", length = 120)
    private String fromValue;

    @Column(name = "to_value", length = 120)
    private String toValue;

    @Column(length = 1000)
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
