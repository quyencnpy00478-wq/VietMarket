package com.vietmarket.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Bảng users: tài khoản người dùng.
 * Mật khẩu luôn được mã hóa bằng BCrypt trước khi lưu (xem UserService).
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false, unique = true, length = 20)
    private String phone;

    @Column(name = "google_subject", length = 255, unique = true)
    private String googleSubject;


    /** Chuỗi BCrypt đã mã hóa - KHÔNG bao giờ trả về client. */
    @Column(nullable = false, length = 255)
    private String password;

    /** Đường dẫn ảnh đại diện, ví dụ /uploads/avatars/abc.jpg */
    @Column(length = 255)
    private String avatar;

    /** Tỉnh/thành phố của người dùng - dùng cho "sản phẩm gần bạn". */
    @Column(length = 100)
    private String province;

    /**
     * Mô tả / giới thiệu cửa hàng của người bán.
     * Hiển thị cho người mua ở trang "Thông tin cửa hàng" (/seller/store).
     */
    @Column(length = 1000)
    private String bio;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    /** false = tài khoản bị admin khóa, không đăng nhập được. */
    @Column(nullable = false)
    private boolean enabled = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_status", nullable = false, length = 16, columnDefinition = "varchar(16) default 'APPROVED'")
    private AccountStatus accountStatus = AccountStatus.APPROVED;

    @Column(name = "reviewed_by")
    private Long reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    public AccountStatus getEffectiveAccountStatus() {
        if (!enabled && accountStatus == AccountStatus.APPROVED) return AccountStatus.SUSPENDED;
        return accountStatus;
    }

    @Column(name = "password_reset_hash", length = 64)
    private String passwordResetHash;

    @Column(name = "password_reset_expires")
    private LocalDateTime passwordResetExpires;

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

    /** Tên gian hàng (được cấp khi duyệt hồ sơ người bán hoặc thiết lập trong Kênh người bán). */
    @Column(name = "store_name", length = 120)
    private String storeName;

    /** Địa chỉ kinh doanh / lấy hàng của người bán. */
    @Column(name = "business_address", length = 255)
    private String businessAddress;

    @Column(name = "selling_approved", nullable = false, columnDefinition = "boolean default false")
    private boolean sellingApproved;

    /** Tiện ích: kiểm tra quyền admin. */
    public boolean isAdmin() {
        return role != null && "ADMIN".equals(role.getName());
    }

    /** Tiện ích: kiểm tra tài khoản có quyền người bán (CUSTOMER hoặc ADMIN). */
    public boolean isSeller() {
        return isAdmin() || role != null && "CUSTOMER".equals(role.getName())
                && sellingApproved && getEffectiveAccountStatus() == AccountStatus.APPROVED;
    }

    /** Tiện ích: kiểm tra tài khoản nhân viên chăm sóc khách hàng (CUSTOMER_SERVICE hoặc ADMIN). */
    public boolean isCustomerService() {
        return role != null && ("CUSTOMER_SERVICE".equals(role.getName()) || "ADMIN".equals(role.getName()));
    }

    /** Tên hiển thị gian hàng (ưu tiên storeName nếu đã có, ngược lại dùng họ tên). */
    public String getDisplayStoreName() {
        return (storeName != null && !storeName.isBlank()) ? storeName : fullName;
    }
}
