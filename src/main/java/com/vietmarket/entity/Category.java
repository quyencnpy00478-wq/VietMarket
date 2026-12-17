package com.vietmarket.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Bảng categories: danh mục sản phẩm (Điện thoại, Thời trang, Nội thất...).
 */
@Entity
@Table(name = "categories")
@Getter
@Setter
@NoArgsConstructor
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    /** Đường dẫn thân thiện, ví dụ dien-thoai */
    @Column(nullable = false, unique = true, length = 120)
    private String slug;

    /** Tên icon Bootstrap Icons, ví dụ bi-phone */
    @Column(length = 60)
    private String icon;

    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    @Column(nullable = false)
    private boolean active = true;

    public Category(String name, String slug, String icon, int sortOrder) {
        this.name = name;
        this.slug = slug;
        this.icon = icon;
        this.sortOrder = sortOrder;
    }
}
