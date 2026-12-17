package com.vietmarket.repository;

import com.vietmarket.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findBySellerIdOrderByCreatedAtDesc(Long sellerId);

    List<Review> findByProductIdOrderByCreatedAtDesc(Long productId);

    interface ProductRating {
        Long getProductId();
        Double getAverage();
        long getReviewCount();
    }

    @Query("""
            SELECT r.product.id AS productId, AVG(r.rating) AS average, COUNT(r) AS reviewCount
            FROM Review r WHERE r.product.id IN :ids GROUP BY r.product.id
            """)
    List<ProductRating> summarizeProducts(@Param("ids") List<Long> ids);

    /** Điểm uy tín trung bình của người bán (0 nếu chưa có đánh giá). */
    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM Review r WHERE r.seller.id = :sellerId")
    Double avgRatingOfSeller(@Param("sellerId") Long sellerId);

    long countBySellerId(Long sellerId);

    /** Kiểm tra người này đã đánh giá đơn hàng này chưa (mỗi đơn chỉ 1 đánh giá). */
    boolean existsByReviewerIdAndOrderId(Long reviewerId, Long orderId);

    /** Điểm trung bình của một sản phẩm. */
    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM Review r WHERE r.product.id = :productId")
    Double avgRatingOfProduct(@Param("productId") Long productId);

    long countByProductId(Long productId);

    /** Đánh giá do một người dùng viết (trang "Đánh giá của tôi"). */
    List<Review> findByReviewerIdOrderByCreatedAtDesc(Long reviewerId);

    /** Dùng khi admin xóa sản phẩm: dọn đánh giá gắn với sản phẩm đó. */
    @Modifying
    @Query("DELETE FROM Review r WHERE r.product.id = :productId")
    int deleteByProductId(@Param("productId") Long productId);

    @Query("""
            SELECT r FROM Review r
            WHERE (:kw IS NULL OR :kw = ''
                   OR LOWER(r.reviewer.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(r.reviewer.email) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(r.seller.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(COALESCE(r.comment, '')) LIKE LOWER(CONCAT('%', :kw, '%')))
              AND (:rating IS NULL OR r.rating = :rating)
            ORDER BY r.createdAt DESC
            """)
    Page<Review> adminSearch(@Param("kw") String kw, @Param("rating") Integer rating, Pageable pageable);
}
