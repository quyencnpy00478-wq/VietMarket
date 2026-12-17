package com.vietmarket.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Bảng orders: đơn hàng.
 * Một đơn thuộc 1 người mua và 1 người bán (mỗi người bán tạo 1 đơn riêng
 * khi giỏ hàng có sản phẩm của nhiều người bán).
 */
@Entity
@Table(name = "orders", indexes = {
        @Index(name = "idx_order_buyer", columnList = "buyer_id"),
        @Index(name = "idx_order_seller", columnList = "seller_id")
})
@Getter
@Setter
@NoArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Mã đơn hiển thị cho người dùng, ví dụ VM20261111A1B2 */
    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "buyer_id", nullable = false)
    private User buyer;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private User seller;

    @Column(name = "total_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "shipping_fee", nullable = false, precision = 15, scale = 2)
    private BigDecimal shippingFee = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    @Column(name = "receiver_name", nullable = false, length = 100)
    private String receiverName;

    @Column(name = "receiver_phone", nullable = false, length = 20)
    private String receiverPhone;

    @Column(name = "shipping_address", nullable = false, length = 400)
    private String shippingAddress;

    @Column(length = 500)
    private String note;

    /** Phương thức thanh toán: COD, BANK, MOMO (mô phỏng). */
    @Column(name = "payment_method", length = 30)
    private String paymentMethod = "COD";

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<OrderDetail> details = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    private LocalDateTime deliveryRecordedAt;

    @Column(length = 48)
    private String packingVideo;

    @Column(length = 48)
    private String unboxingVideo;

    public LocalDateTime getReturnWindowStart() {
        return deliveryRecordedAt != null ? deliveryRecordedAt : updatedAt;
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

    /** Tổng tiền cuối cùng = tiền hàng + phí vận chuyển. */
    public BigDecimal getGrandTotal() {
        return totalAmount.add(shippingFee == null ? BigDecimal.ZERO : shippingFee);
    }

    public int getTotalQuantity() {
        return details.stream().mapToInt(OrderDetail::getQuantity).sum();
    }
}
