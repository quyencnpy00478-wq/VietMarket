package com.vietmarket.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.LinkedHashMap;
import java.util.Map;

/** Thông tin bổ sung do người bán hoặc quản trị viên xác nhận. */
@Entity
@Table(name = "product_information")
@Getter
@Setter
public class ProductInformation {
    @Id
    @Column(name = "product_id")
    private Long productId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Product product;

    @Column(columnDefinition = "TEXT")
    private String highlights;

    @Column(name = "usage_and_care", columnDefinition = "TEXT")
    private String usageAndCare;

    @Column(name = "package_contents", columnDefinition = "TEXT")
    private String packageContents;

    @Column(columnDefinition = "TEXT")
    private String warranty;

    @Column(name = "return_policy", columnDefinition = "TEXT")
    private String returnPolicy;

    @Column(name = "video_url", length = 500)
    private String videoUrl;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, String> specifications = new LinkedHashMap<>();
}
