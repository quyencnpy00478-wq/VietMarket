package com.vietmarket.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Hồ sơ đăng ký trở thành người bán.
 * Mỗi tài khoản chỉ được có một hồ sơ đang chờ duyệt tại một thời điểm.
 */
@Entity
@Table(name = "seller_applications", indexes = {
        @Index(name = "idx_seller_app_user", columnList = "user_id"),
        @Index(name = "idx_seller_app_status", columnList = "status"),
        @Index(name = "idx_seller_app_submitted", columnList = "last_submitted_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SellerApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // --- Nhóm thông tin người bán ---
    @Column(name = "seller_full_name", nullable = false, length = 120)
    private String sellerFullName;

    @Column(name = "seller_email", nullable = false, length = 150)
    private String sellerEmail;

    @Column(name = "seller_phone", nullable = false, length = 20)
    private String sellerPhone;

    @Column(name = "seller_address", nullable = false, length = 255)
    private String sellerAddress;

    // --- Nhóm thông tin gian hàng ---
    @Column(name = "store_name", nullable = false, length = 120)
    private String storeName;

    @Column(name = "store_description", nullable = false, length = 500)
    private String storeDescription;

    @Column(name = "business_address", nullable = false, length = 255)
    private String businessAddress;

    // --- Trạng thái & xét duyệt ---
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private SellerApplicationStatus status = SellerApplicationStatus.PENDING;

    @Column(name = "rejection_reason", length = 1000)
    private String rejectionReason;

    @Column(name = "submitted_count", nullable = false)
    @Builder.Default
    private Integer submittedCount = 1;

    @Column(name = "last_submitted_at", nullable = false)
    private LocalDateTime lastSubmittedAt;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @Version
    @Builder.Default
    private Long version = 0L;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    @Builder.Default
    private List<SellerApplicationProduct> products = new ArrayList<>();

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt DESC, id DESC")
    @Builder.Default
    private List<SellerApplicationHistory> histories = new ArrayList<>();

    public void addProduct(SellerApplicationProduct product) {
        product.setApplication(this);
        this.products.add(product);
    }

    public void addHistory(SellerApplicationHistory history) {
        history.setApplication(this);
        this.histories.add(history);
    }
}

