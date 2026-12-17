package com.vietmarket.repository;

import com.vietmarket.entity.RefundRequest;
import com.vietmarket.entity.RefundStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RefundRequestRepository extends JpaRepository<RefundRequest, Long> {

    long countByStatusIn(List<RefundStatus> statuses);

    Optional<RefundRequest> findByCode(String code);

    long countByStatus(RefundStatus status);

    List<RefundRequest> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<RefundRequest> findByReturnRequestId(Long returnRequestId);

    List<RefundRequest> findTop10ByOrderByCreatedAtDesc();

    @Query("""
            SELECT r FROM RefundRequest r
            WHERE (:kw IS NULL OR :kw = ''
                   OR LOWER(r.code) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(r.order.code) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(r.customer.fullName) LIKE LOWER(CONCAT('%', :kw, '%')))
              AND (:status IS NULL OR r.status = :status)
            ORDER BY r.createdAt DESC
            """)
    Page<RefundRequest> search(@Param("kw") String kw,
                               @Param("status") RefundStatus status,
                               Pageable pageable);
}
