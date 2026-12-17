package com.vietmarket.repository;

import com.vietmarket.entity.Favorite;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    List<Favorite> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<Favorite> findByUserIdAndProductId(Long userId, Long productId);

    boolean existsByUserIdAndProductId(Long userId, Long productId);

    long countByUserId(Long userId);

    void deleteByUserIdAndProductId(Long userId, Long productId);

    /** Dùng khi admin xóa sản phẩm: dọn lượt yêu thích để không vi phạm khóa ngoại. */
    @Modifying
    @Query("DELETE FROM Favorite f WHERE f.product.id = :productId")
    int deleteByProductId(@Param("productId") Long productId);

    @Query("""
            SELECT f FROM Favorite f
            WHERE (:kw IS NULL OR :kw = ''
                   OR LOWER(f.user.email) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(f.user.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(f.product.name) LIKE LOWER(CONCAT('%', :kw, '%')))
            ORDER BY f.createdAt DESC
            """)
    Page<Favorite> adminSearch(@Param("kw") String kw, Pageable pageable);
}
