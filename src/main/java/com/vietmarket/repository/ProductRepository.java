package com.vietmarket.repository;

import com.vietmarket.entity.Product;
import com.vietmarket.entity.ProductStatus;
import com.vietmarket.entity.TradeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByCategoryId(Long categoryId);
    List<Product> findByStatus(ProductStatus status);
    List<Product> findByPriceBetween(BigDecimal min, BigDecimal max);
    List<Product> findByNameContainingIgnoreCase(String keyword);

    boolean existsByDemoCatalogKey(String demoCatalogKey);

    /**
     * Tìm kiếm + lọc sản phẩm cho trang danh sách.
     * Mọi tham số đều có thể null = bỏ qua điều kiện đó.
     * Chỉ lấy sản phẩm đang hiển thị (không HIDDEN).
     *
     * SỬA LỖI: trước đây chỉ loại HIDDEN, nên sản phẩm đã bán (SOLD) vẫn nằm
     * trong danh sách — người mua bấm vào thì không thêm giỏ được, gây cảm giác
     * "sản phẩm lỗi". Nay loại cả SOLD khi người dùng KHÔNG chủ động lọc theo
     * trạng thái (nếu họ chọn "Đã bán" thì :status có giá trị và vẫn xem được).
     */
    @Query("""
            SELECT DISTINCT p FROM Product p
            WHERE p.status NOT IN (com.vietmarket.entity.ProductStatus.HIDDEN,
                                   com.vietmarket.entity.ProductStatus.PENDING,
                                   com.vietmarket.entity.ProductStatus.REJECTED)
              AND (:status IS NOT NULL
                   OR p.status <> com.vietmarket.entity.ProductStatus.SOLD)
              AND (:kw IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(p.description) LIKE LOWER(CONCAT('%', :kw, '%')))
              AND (:categoryId IS NULL OR p.category.id = :categoryId)
              AND (:province IS NULL OR p.province = :province)
              AND (:minPrice IS NULL OR p.price >= :minPrice)
              AND (:maxPrice IS NULL OR p.price <= :maxPrice)
              AND (:condition IS NULL OR p.condition = :condition)
              AND (:tradeType IS NULL OR p.tradeType = :tradeType)
              AND (:status IS NULL OR p.status = :status)
            """)
    Page<Product> search(@Param("kw") String keyword,
                         @Param("categoryId") Long categoryId,
                         @Param("province") String province,
                         @Param("minPrice") BigDecimal minPrice,
                         @Param("maxPrice") BigDecimal maxPrice,
                         @Param("condition") com.vietmarket.entity.ProductCondition condition,
                         @Param("tradeType") TradeType tradeType,
                         @Param("status") ProductStatus status,
                         Pageable pageable);

    /**
     * Tìm kiếm cho SÀN TRAO ĐỔI HÀNG HÓA.
     * Khác với search() ở chỗ: chỉ lấy sản phẩm có hình thức EXCHANGE hoặc BOTH
     * (BOTH = vừa bán vừa trao đổi), và chỉ lấy sản phẩm còn hàng.
     */
    @Query("""
            SELECT DISTINCT p FROM Product p
            WHERE p.status = com.vietmarket.entity.ProductStatus.AVAILABLE
              AND p.tradeType IN (com.vietmarket.entity.TradeType.EXCHANGE,
                                  com.vietmarket.entity.TradeType.BOTH)
              AND (:kw IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(p.description) LIKE LOWER(CONCAT('%', :kw, '%')))
              AND (:categoryId IS NULL OR p.category.id = :categoryId)
              AND (:province IS NULL OR p.province = :province)
            """)
    Page<Product> searchExchange(@Param("kw") String keyword,
                                 @Param("categoryId") Long categoryId,
                                 @Param("province") String province,
                                 Pageable pageable);

    List<Product> findTop8ByStatusOrderByCreatedAtDesc(ProductStatus status);

    List<Product> findTop8ByFeaturedTrueAndStatusOrderByCreatedAtDesc(ProductStatus status);

    List<Product> findTop8ByTradeTypeInAndStatusOrderByCreatedAtDesc(List<TradeType> types, ProductStatus status);

    List<Product> findTop8ByStatusOrderByViewCountDesc(ProductStatus status);

    List<Product> findTop8ByStatusAndProvinceOrderByCreatedAtDesc(ProductStatus status, String province);

    List<Product> findBySellerIdOrderByCreatedAtDesc(Long sellerId);

    List<Product> findBySellerIdAndStatusNot(Long sellerId, ProductStatus status);

    List<Product> findByCategoryIdAndStatusAndIdNot(Long categoryId, ProductStatus status, Long excludeId);

    long countBySellerId(Long sellerId);

    long countByStatus(ProductStatus status);

    long countByCategoryId(Long categoryId);

    /** Sản phẩm đang giảm giá (có original_price > price). */
    @Query("""
            SELECT p FROM Product p
            WHERE p.status = com.vietmarket.entity.ProductStatus.AVAILABLE
              AND p.originalPrice IS NOT NULL
              AND p.originalPrice > p.price
            ORDER BY p.createdAt DESC
            """)
    List<Product> findDiscounted(Pageable pageable);

    /** Đếm số sản phẩm theo từng danh mục - dùng cho thống kê admin. */
    @Query("SELECT p.category.name, COUNT(p) FROM Product p GROUP BY p.category.name")
    List<Object[]> countGroupByCategory();

    @Query("""
            SELECT p FROM Product p
            WHERE (:kw IS NULL OR :kw = ''
                   OR LOWER(p.name) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(p.seller.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(p.seller.email) LIKE LOWER(CONCAT('%', :kw, '%')))
              AND (:categoryId IS NULL OR p.category.id = :categoryId)
              AND (:status IS NULL OR p.status = :status)
            ORDER BY p.createdAt DESC
            """)
    Page<Product> adminSearch(@Param("kw") String kw,
                              @Param("categoryId") Long categoryId,
                              @Param("status") ProductStatus status,
                              Pageable pageable);
}
