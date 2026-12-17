package com.vietmarket.repository;

import com.vietmarket.entity.Order;
import com.vietmarket.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("""
            SELECT b.email, b.fullName, COUNT(o.id), SUM(o.totalAmount), MIN(o.createdAt), MAX(o.createdAt)
            FROM Order o JOIN o.buyer b WHERE o.status = :status
            GROUP BY b.id, b.email, b.fullName ORDER BY COUNT(o.id) DESC, b.id ASC
            """)
    List<Object[]> buyerReport(@Param("status") OrderStatus status, Pageable pageable);

    @Query("""
            SELECT s.id, s.fullName, s.email, COUNT(o.id), SUM(o.totalAmount)
            FROM Order o JOIN o.seller s WHERE o.status = :status
            GROUP BY s.id, s.fullName, s.email ORDER BY COUNT(o.id) DESC, s.id ASC
            """)
    List<Object[]> sellerReport(@Param("status") OrderStatus status, Pageable pageable);

    long countByBuyerIdAndStatus(Long buyerId, OrderStatus status);
    long countBySellerIdAndStatusIn(Long sellerId, List<OrderStatus> statuses);

    List<Order> findByBuyerIdOrderByCreatedAtDesc(Long buyerId);

    List<Order> findBySellerIdOrderByCreatedAtDesc(Long sellerId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findForStatusUpdate(@Param("id") Long id);

    Optional<Order> findByCode(String code);

    Page<Order> findAllByOrderByCreatedAtDesc(Pageable pageable);

    long countByStatus(OrderStatus status);

    long countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            OrderStatus status, java.time.LocalDateTime start, java.time.LocalDateTime end);

    long countBySellerId(Long sellerId);

    /** 8 đơn hàng mới nhất - dùng cho bảng "Đơn hàng mới nhất" ở dashboard admin. */
    List<Order> findTop8ByOrderByCreatedAtDesc();

    /** Tổng doanh thu của một người bán (chỉ tính đơn đã hoàn tất). */
    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o
            WHERE o.seller.id = :sellerId AND o.status = com.vietmarket.entity.OrderStatus.COMPLETED
            """)
    BigDecimal sumRevenueBySeller(@Param("sellerId") Long sellerId);

    /** Tổng doanh thu toàn sàn. */
    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o
            WHERE o.status = com.vietmarket.entity.OrderStatus.COMPLETED
            """)
    BigDecimal sumTotalRevenue();

    /** Doanh thu theo tháng trong năm hiện tại - dùng vẽ biểu đồ admin. */
    @Query(value = """
            SELECT MONTH(created_at) AS m, COALESCE(SUM(total_amount), 0) AS total
            FROM orders
            WHERE status = 'COMPLETED' AND YEAR(created_at) = YEAR(CURDATE())
            GROUP BY MONTH(created_at)
            ORDER BY m
            """, nativeQuery = true)
    List<Object[]> revenueByMonth();

    /** Doanh thu của một ngày cụ thể (chỉ tính đơn đã hoàn tất) - dùng vẽ biểu đồ 7 ngày. */
    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o
            WHERE o.status = com.vietmarket.entity.OrderStatus.COMPLETED
              AND FUNCTION('DATE', o.createdAt) = :day
            """)
    BigDecimal sumRevenueByDay(@Param("day") java.time.LocalDate day);

    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o
            WHERE o.status = com.vietmarket.entity.OrderStatus.COMPLETED
              AND o.createdAt >= :start AND o.createdAt < :end
            """)
    BigDecimal revenueInPeriod(@Param("start") java.time.LocalDateTime start,
                               @Param("end") java.time.LocalDateTime end);

    /** Kiểm tra người dùng đã mua sản phẩm này trong đơn hoàn tất chưa (để cho phép đánh giá). */
    @Query("""
            SELECT COUNT(o) FROM Order o JOIN o.details d
            WHERE o.buyer.id = :buyerId AND d.product.id = :productId
              AND o.status = com.vietmarket.entity.OrderStatus.COMPLETED
            """)
    long countCompletedPurchase(@Param("buyerId") Long buyerId, @Param("productId") Long productId);

    @Query("""
            SELECT o FROM Order o
            WHERE (:kw IS NULL OR :kw = ''
                   OR LOWER(o.code) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(o.buyer.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(o.buyer.email) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(o.seller.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(o.seller.email) LIKE LOWER(CONCAT('%', :kw, '%')))
              AND (:status IS NULL OR o.status = :status)
            ORDER BY o.createdAt DESC
            """)
    Page<Order> adminSearch(@Param("kw") String kw,
                            @Param("status") OrderStatus status,
                            Pageable pageable);

    long countByBuyerId(Long buyerId);
}
