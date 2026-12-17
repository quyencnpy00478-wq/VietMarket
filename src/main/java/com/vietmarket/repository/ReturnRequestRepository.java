package com.vietmarket.repository;

import com.vietmarket.entity.ReturnRequest;
import com.vietmarket.entity.ReturnStatus;
import com.vietmarket.entity.PickupStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long> {

    long countByStatusIn(List<ReturnStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ReturnRequest r WHERE r.id = :id")
    Optional<ReturnRequest> findForUpdate(@Param("id") Long id);

    List<ReturnRequest> findByOrderIdOrderByCreatedAtDesc(Long orderId);

    long countBySellerIdAndPickupStatus(Long sellerId, PickupStatus status);

    long countByCustomerIdAndPickupStatus(Long customerId, PickupStatus status);

    Optional<ReturnRequest> findByCode(String code);

    long countByStatus(ReturnStatus status);

    List<ReturnRequest> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<ReturnRequest> findByOrderId(Long orderId);

    boolean existsByOrderIdAndStatusNot(Long orderId, ReturnStatus status);

    List<ReturnRequest> findTop10ByOrderByCreatedAtDesc();

    @Query("""
            SELECT r FROM ReturnRequest r
            WHERE (:kw IS NULL OR :kw = ''
                   OR LOWER(r.code) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(r.order.code) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(r.customer.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(r.customer.email) LIKE LOWER(CONCAT('%', :kw, '%')))
              AND (:status IS NULL OR r.status = :status)
            ORDER BY r.createdAt DESC
            """)
    Page<ReturnRequest> search(@Param("kw") String kw,
                               @Param("status") ReturnStatus status,
                               Pageable pageable);

    @Query("SELECT COUNT(r) FROM ReturnRequest r WHERE r.createdAt BETWEEN :from AND :to")
    long countBetween(@Param("from") java.time.LocalDateTime from, @Param("to") java.time.LocalDateTime to);
}
