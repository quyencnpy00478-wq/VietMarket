package com.vietmarket.repository;

import com.vietmarket.entity.ProductReport;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface ProductReportRepository extends JpaRepository<ProductReport, Long> {

    long countByResolvedAtIsNull();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ProductReport r WHERE r.id = :id")
    Optional<ProductReport> findForResolution(@Param("id") Long id);
}
