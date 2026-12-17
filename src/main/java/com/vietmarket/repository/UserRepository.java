package com.vietmarket.repository;

import com.vietmarket.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @org.springframework.data.jpa.repository.Modifying
    @Query("""
            UPDATE User u SET u.accountStatus = com.vietmarket.entity.AccountStatus.APPROVED
            WHERE u.enabled = true AND u.accountStatus = com.vietmarket.entity.AccountStatus.PENDING
              AND u.role.id IN (SELECT r.id FROM Role r WHERE r.name = 'CUSTOMER')
            """)
    int activatePendingCustomers();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.email = :email")
    Optional<User> findForPasswordReset(@Param("email") String email);

    Optional<User> findByEmail(String email);

    Optional<User> findByGoogleSubject(String googleSubject);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    @org.springframework.data.jpa.repository.Modifying
    @Query("UPDATE User u SET u.role = :target WHERE u.role.id IN :legacyIds")
    int migrateCustomerRoles(@Param("target") com.vietmarket.entity.Role target,
                             @Param("legacyIds") List<Long> legacyIds);

    long countByAccountStatus(com.vietmarket.entity.AccountStatus status);

    long countByAccountStatusAndEnabledTrue(com.vietmarket.entity.AccountStatus status);

    long countByRoleNameAndSellingApprovedTrue(String roleName);

    long countByEnabledFalse();

    @org.springframework.data.jpa.repository.Modifying
    @Query("""
            UPDATE User u SET u.sellingApproved = true
            WHERE u.sellingApproved = false AND (
                u.role.id IN (SELECT r.id FROM Role r WHERE r.name = 'SELLER')
                OR EXISTS (SELECT a.id FROM SellerApplication a WHERE a.user.id = u.id
                    AND a.status = com.vietmarket.entity.SellerApplicationStatus.APPROVED))
            """)
    int restoreApprovedSellers();

    long countByRoleName(String roleName);

    /** Tìm kiếm người dùng cho trang admin (theo tên hoặc email). */
    @Query("""
            SELECT u FROM User u
            WHERE (:kw IS NULL OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :kw, '%')))
            """)
    Page<User> search(@Param("kw") String keyword, Pageable pageable);

    List<User> findByProvince(String province);

    List<User> findByRoleName(String roleName);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT u FROM User u
            WHERE (:kw IS NULL OR :kw = ''
                   OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(u.phone) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(COALESCE(u.storeName, '')) LIKE LOWER(CONCAT('%', :kw, '%')))
              AND (:roleName IS NULL OR :roleName = '' OR u.role.name = :roleName)
              AND (:enabled IS NULL OR u.enabled = :enabled)
            ORDER BY u.createdAt DESC
            """)
    Page<User> adminSearch(@Param("kw") String kw,
                           @Param("roleName") String roleName,
                           @Param("enabled") Boolean enabled,
                           Pageable pageable);
    @Query("""
            SELECT u FROM User u
            WHERE (:kw IS NULL OR :kw = ''
                   OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(u.phone) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(COALESCE(u.storeName, '')) LIKE LOWER(CONCAT('%', :kw, '%')))
              AND (:roleName IS NULL OR :roleName = '' OR u.role.name = :roleName)
              AND (:enabled IS NULL OR u.enabled = :enabled)
              AND (:accountStatus IS NULL
                   OR (:accountStatus = com.vietmarket.entity.AccountStatus.SUSPENDED
                       AND (u.accountStatus = :accountStatus OR (u.enabled = false
                            AND u.accountStatus = com.vietmarket.entity.AccountStatus.APPROVED)))
                   OR (u.accountStatus = :accountStatus AND
                        (:accountStatus <> com.vietmarket.entity.AccountStatus.APPROVED OR u.enabled = true)))
            ORDER BY u.createdAt DESC
            """)
    Page<User> adminSearchWithStatus(@Param("kw") String kw,
                           @Param("roleName") String roleName,
                           @Param("enabled") Boolean enabled,
                           @Param("accountStatus") com.vietmarket.entity.AccountStatus accountStatus,
                           Pageable pageable);

    @Query("""
            SELECT u FROM User u
            WHERE u.role.name = 'CUSTOMER'
              AND u.sellingApproved = true
              AND (:kw IS NULL OR :kw = ''
                   OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(u.phone) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(COALESCE(u.storeName, '')) LIKE LOWER(CONCAT('%', :kw, '%')))
            ORDER BY u.createdAt DESC
            """)
    Page<User> adminSearchApprovedStores(@Param("kw") String kw, Pageable pageable);
}
