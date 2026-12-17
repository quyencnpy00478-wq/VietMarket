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
 * Bảng exchange_requests: yêu cầu trao đổi hàng hóa.
 *
 * Luồng: requester (người gửi) muốn lấy targetProduct của owner (người đăng),
 * và đổi bằng offeredProduct của mình, có thể kèm thêm tiền (cashDifference).
 */
@Entity
@Table(name = "exchange_requests", indexes = {
        @Index(name = "idx_ex_requester", columnList = "requester_id"),
        @Index(name = "idx_ex_owner", columnList = "owner_id")
})
@Getter
@Setter
@NoArgsConstructor
public class ExchangeRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    /** Người gửi đề nghị trao đổi. */
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "requester_id", nullable = false)
    private User requester;

    /** Người đăng sản phẩm (chủ sản phẩm đích). */
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    /** Sản phẩm mà requester MUỐN LẤY. */
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "target_product_id", nullable = false)
    private Product targetProduct;

    /** Sản phẩm mà requester ĐEM ĐỔI. */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "offered_product_id")
    private Product offeredProduct;

    /** Số tiền requester bù thêm cho owner (0 nếu trao đổi ngang). */
    @Column(name = "cash_difference", precision = 15, scale = 2)
    private BigDecimal cashDifference = BigDecimal.ZERO;

    @Column(length = 1000)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExchangeStatus status = ExchangeStatus.PENDING;

    /** Ghi chú thương lượng gần nhất (hai bên cập nhật khi thương lượng). */
    @Column(name = "negotiation_note", length = 1000)
    private String negotiationNote;

    @OneToMany(mappedBy = "exchangeRequest", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<ExchangeItem> items = new ArrayList<>();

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

    /** Kiểm tra một user có phải một trong hai bên của giao dịch. */
    public boolean involves(Long userId) {
        return (requester != null && requester.getId().equals(userId))
                || (owner != null && owner.getId().equals(userId));
    }
}
