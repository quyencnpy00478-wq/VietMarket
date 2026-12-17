package com.vietmarket.repository;

import com.vietmarket.entity.SellerApplication;
import com.vietmarket.entity.SellerApplicationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SellerApplicationRepository extends JpaRepository<SellerApplication, Long> {

    Optional<SellerApplication> findFirstByUserIdOrderByCreatedAtDesc(Long userId);

    List<SellerApplication> findByUserIdOrderByCreatedAtDesc(Long userId);

    boolean existsByUserIdAndStatus(Long userId, SellerApplicationStatus status);

    Optional<SellerApplication> findFirstByUserIdAndStatusOrderByCreatedAtDesc(Long userId, SellerApplicationStatus status);

    long countByStatus(SellerApplicationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT sa FROM SellerApplication sa WHERE sa.id = :id")
    Optional<SellerApplication> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT sa FROM SellerApplication sa
            JOIN FETCH sa.user u
            WHERE (:status IS NULL OR sa.status = :status)
              AND (:kw IS NULL OR :kw = '' OR
                   LOWER(sa.sellerFullName) LIKE LOWER(CONCAT('%', :kw, '%')) OR
                   LOWER(sa.sellerEmail) LIKE LOWER(CONCAT('%', :kw, '%')) OR
                   LOWER(sa.storeName) LIKE LOWER(CONCAT('%', :kw, '%')) OR
                   LOWER(u.email) LIKE LOWER(CONCAT('%', :kw, '%')) OR
                   LOWER(u.fullName) LIKE LOWER(CONCAT('%', :kw, '%')))
            ORDER BY sa.lastSubmittedAt DESC, sa.id DESC
            """)
    Page<SellerApplication> searchAdmin(
            @Param("kw") String kw,
            @Param("status") SellerApplicationStatus status,
            Pageable pageable);
}

