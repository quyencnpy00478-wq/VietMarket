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
 * Bảng products: sản phẩm đăng bán / đăng trao đổi.
 * Quan hệ: nhiều sản phẩm thuộc 1 danh mục, 1 người bán; 1 sản phẩm có nhiều ảnh.
 */
@Entity
@Table(name = "products", indexes = {
        @Index(name = "idx_product_status", columnList = "status"),
        @Index(name = "idx_product_province", columnList = "province"),
        @Index(name = "idx_product_price", columnList = "price")
})
@Getter
@Setter
@NoArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    /** Giá bán. Với sản phẩm chỉ trao đổi, giá này là giá tham khảo. */
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal price = BigDecimal.ZERO;

    /** Giá gốc (để hiển thị gạch ngang). Có thể null. */
    @Column(name = "original_price", precision = 15, scale = 2)
    private BigDecimal originalPrice;

    @Column(nullable = false)
    private Integer quantity = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "product_condition", nullable = false, length = 20)
    private ProductCondition condition = ProductCondition.GOOD;

    @Enumerated(EnumType.STRING)
    @Column(name = "trade_type", nullable = false, length = 20)
    private TradeType tradeType = TradeType.SALE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProductStatus status = ProductStatus.AVAILABLE;

    /** Tỉnh/thành phố của người bán - dùng lọc "gần bạn". */
    @Column(length = 100)
    private String province;

    @Column(length = 150)
    private String ward;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private User seller;

    @Column(name = "view_count", nullable = false)
    private Integer viewCount = 0;

    /** Sản phẩm nổi bật (admin bật) - hiển thị ở khối "Nổi bật" trang chủ. */
    @Column(nullable = false)
    private boolean featured = false;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("sortOrder ASC")
    private List<ProductImage> images = new ArrayList<>();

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

    /** Ảnh đại diện: ảnh đầu tiên, hoặc ảnh mặc định nếu chưa có. */
    public String getMainImage() {
        if (images != null && !images.isEmpty()) {
            return images.get(0).getUrl();
        }
        return "/images/no-image.svg";
    }

    /** Phần trăm giảm giá, 0 nếu không giảm. */
    public int getDiscountPercent() {
        if (originalPrice == null || originalPrice.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        if (originalPrice.compareTo(price) <= 0) {
            return 0;
        }
        return originalPrice.subtract(price)
                .multiply(BigDecimal.valueOf(100))
                .divide(originalPrice, 0, java.math.RoundingMode.HALF_UP)
                .intValue();
    }

    /** Khóa nội bộ phục vụ nhập catalog demo; giao diện vẫn dùng ID. */
    @Column(name = "demo_catalog_key", length = 20, unique = true)
    private String demoCatalogKey;

    @Column(name = "moderation_reason", length = 450)
    private String moderationReason;

    public boolean isAvailable() {
        return status == ProductStatus.AVAILABLE && quantity != null && quantity > 0;
    }
}
