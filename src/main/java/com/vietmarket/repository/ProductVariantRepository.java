package com.vietmarket.repository;

import com.vietmarket.entity.ProductStatus;
import com.vietmarket.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {
    boolean existsByProductIdOrItemId(Long productId, Long itemId);

    @Query("""
            SELECT v FROM ProductVariant v
            JOIN v.product p JOIN FETCH v.item i
            WHERE p.id = :productId AND p.status <> :hidden AND i.id <> p.id
              AND i.seller.id = p.seller.id AND i.status <> :hidden
              AND i.status NOT IN (com.vietmarket.entity.ProductStatus.PENDING, com.vietmarket.entity.ProductStatus.REJECTED)
            ORDER BY v.id
            """)
    List<ProductVariant> findVisibleOptions(Long productId, ProductStatus hidden);
}
