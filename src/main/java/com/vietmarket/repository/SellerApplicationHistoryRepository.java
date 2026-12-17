package com.vietmarket.repository;

import com.vietmarket.entity.SellerApplicationHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SellerApplicationHistoryRepository extends JpaRepository<SellerApplicationHistory, Long> {
    List<SellerApplicationHistory> findByApplicationIdOrderByCreatedAtDescIdDesc(Long applicationId);
}

