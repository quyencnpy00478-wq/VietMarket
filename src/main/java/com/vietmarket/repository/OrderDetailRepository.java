package com.vietmarket.repository;

import com.vietmarket.entity.OrderDetail;
import com.vietmarket.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderDetailRepository extends JpaRepository<OrderDetail, Long> {

    @Query("""
            SELECT c.name, SUM(d.unitPrice * d.quantity), COUNT(DISTINCT o.id),
                   MAX(d.unitPrice), MIN(d.unitPrice), AVG(d.unitPrice)
            FROM OrderDetail d JOIN d.order o JOIN d.product p JOIN p.category c
            WHERE o.status = :status GROUP BY c.id, c.name ORDER BY SUM(d.unitPrice * d.quantity) DESC
            """)
    List<Object[]> categoryReport(@Param("status") OrderStatus status);

    List<OrderDetail> findByOrderId(Long orderId);
    List<OrderDetail> findByProductId(Long productId);

    boolean existsByProductId(Long productId);


    interface ProductSales {
        Long getProductId();
        long getUnits();
    }

    @Query("""
            SELECT d.product.id AS productId, SUM(d.quantity) AS units
            FROM OrderDetail d JOIN d.order o
            WHERE d.product.id IN :ids AND o.status = :status
            GROUP BY d.product.id
            """)
    List<ProductSales> summarizeSales(@Param("ids") List<Long> ids, @Param("status") OrderStatus status);

    /**
     * Dùng khi admin xóa sản phẩm: gỡ liên kết tới sản phẩm nhưng GIỮ LẠI đơn hàng.
     * Đơn cũ vẫn phải xem được lịch sử (tên, ảnh, giá đã lưu trong order_details).
     */
    @Modifying
    @Query("UPDATE OrderDetail d SET d.product = null WHERE d.product.id = :productId")
    int detachProduct(@Param("productId") Long productId);
}
