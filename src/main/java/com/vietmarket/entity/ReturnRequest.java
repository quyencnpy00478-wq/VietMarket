package com.vietmarket.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Bảng return_requests: yêu cầu đổi/trả sản phẩm.
 * Gắn với một đơn hàng cụ thể; lưu lý do, mô tả, ảnh minh chứng và
 * trạng thái hoàn tiền (đi qua quy trình phê duyệt).
 */
@Entity
@Table(name = "return_requests", indexes = {
        @Index(name = "idx_return_order", columnList = "order_id"),
        @Index(name = "idx_return_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
public class ReturnRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "order_detail_id")
    private OrderDetail orderDetail;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private User seller;

    @Column(nullable = false, length = 200)
    private String reason;

    @Column(columnDefinition = "TEXT")
    private String description;

    /** Ảnh minh chứng (đường dẫn upload). */
    @Column(name = "evidence_url", length = 500)
    private String evidenceUrl;

    @Column(nullable = false)
    private Integer quantity = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReturnStatus status = ReturnStatus.PENDING;

    /** Số tiền đề nghị hoàn (nếu có). */
    @Column(name = "refund_amount", precision = 15, scale = 2)
    private BigDecimal refundAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "refund_status", nullable = false, length = 30)
    private RefundStatus refundStatus = RefundStatus.NONE;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "decided_by")
    private User decidedBy;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @Column(name = "decision_note", length = 1000)
    private String decisionNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /** Null for historical requests or decisions that do not require a pickup. */
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private PickupStatus pickupStatus;

    private LocalDate pickupDate;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PickupWindow pickupWindow;

    @Column(length = 120)
    private String pickupName;

    @Column(length = 16)
    private String pickupPhone;

    @Column(length = 500)
    private String pickupAddress;

    @Column(length = 6)
    private String pickupPin;

    @Column(length = 450)
    private String pickupIssue;

    private LocalDateTime pickupBookedAt;
    private LocalDateTime pickupScheduledAt;
    private LocalDateTime pickupCollectedAt;
    private LocalDateTime pickupReceivedAt;

    @Getter(AccessLevel.NONE)
    private Boolean sellerReviewRequired;
    private LocalDateTime buyerHandedOverAt;

    public boolean isSellerReviewRequired() {
        return Boolean.TRUE.equals(sellerReviewRequired);
    }

    public boolean isAwaitingSellerReview() {
        return pickupStatus == null && (status == ReturnStatus.PENDING || status == ReturnStatus.RECEIVED);
    }

    public boolean isSellerRefundPayable() {
        return (status == ReturnStatus.APPROVED || status == ReturnStatus.RETURNING || status == ReturnStatus.COMPLETED)
                && !isPickupPending() && (!isSellerReviewRequired() || pickupStatus == PickupStatus.RECEIVED)
                && (refundStatus == RefundStatus.PENDING || refundStatus == RefundStatus.APPROVED);
    }

    public String getReturnProgressLabel() {
        return isAwaitingSellerReview()
                ? "Chờ người bán xác nhận" : status.getLabel();
    }

    public String getRefundProgressLabel() {
        return isSellerReviewRequired() && status.isOpen() && refundStatus == RefundStatus.NONE
                && refundAmount != null && refundAmount.signum() > 0
                ? "Chờ hoàn tất trả hàng" : refundStatus.getLabel();
    }

    public String getPickupCode() { return "LH-" + code; }

    public boolean isPickupPending() {
        return pickupStatus != null && pickupStatus != PickupStatus.RECEIVED;
    }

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
