package com.vietmarket.repository;

import com.vietmarket.entity.ExchangeItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExchangeItemRepository extends JpaRepository<ExchangeItem, Long> {

    boolean existsByProductId(Long productId);


    /** Dùng khi xóa sản phẩm: dọn dòng chi tiết trao đổi tham chiếu sản phẩm. */
    @Modifying
    @Query("DELETE FROM ExchangeItem i WHERE i.product.id = :productId")
    int deleteByProductId(@Param("productId") Long productId);

    /** Dùng khi xóa sản phẩm: dọn dòng chi tiết thuộc một yêu cầu trao đổi. */
    @Modifying
    @Query("DELETE FROM ExchangeItem i WHERE i.exchangeRequest.id = :requestId")
    int deleteByRequestId(@Param("requestId") Long requestId);
}
