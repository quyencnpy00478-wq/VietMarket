package com.vietmarket.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Bảng roles: lưu các vai trò trong hệ thống (USER, ADMIN).
 * Mỗi user chỉ có MỘT vai trò (quan hệ nhiều-1 từ users sang roles).
 */
@Entity
@Table(name = "roles")
@Getter
@Setter
@NoArgsConstructor
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Tên vai trò, ví dụ USER hoặc ADMIN. Dùng làm authority của Spring Security. */
    @Column(nullable = false, unique = true, length = 30)
    private String name;

    @Column(length = 200)
    private String description;

    public Role(String name, String description) {
        this.name = name;
        this.description = description;
    }
}
