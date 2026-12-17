package com.vietmarket.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "product_reports", uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "reporter_id"}))
public class ProductReport {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "product_id", nullable = false)
    private Long productId;
    @Column(name = "reporter_id", nullable = false)
    private Long reporterId;
    @Column(nullable = false, length = 200)
    private String productName;
    @Column(nullable = false, length = 450)
    private String reason;
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
    private Long resolvedBy;
    private LocalDateTime resolvedAt;
    @Column(length = 450)
    private String resolution;
}
