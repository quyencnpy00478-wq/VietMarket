package com.vietmarket.repository;

import com.vietmarket.entity.ProductInformation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductInformationRepository extends JpaRepository<ProductInformation, Long> {
}
