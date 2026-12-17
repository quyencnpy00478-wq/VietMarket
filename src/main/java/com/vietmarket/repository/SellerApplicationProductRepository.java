package com.vietmarket.repository;

import com.vietmarket.entity.SellerApplicationProduct;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SellerApplicationProductRepository extends JpaRepository<SellerApplicationProduct, Long> {

    long countByCategoryId(Long categoryId);
}

