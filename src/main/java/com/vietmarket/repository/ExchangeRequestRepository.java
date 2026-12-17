package com.vietmarket.repository;

import com.vietmarket.entity.ExchangeRequest;
import com.vietmarket.entity.ExchangeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ExchangeRequestRepository extends JpaRepository<ExchangeRequest, Long> {

    long countByOwnerIdAndStatusIn(Long ownerId, List<ExchangeStatus> statuses);

    Optional<ExchangeRequest> findByCode(String code);

    /** Tất cả yêu cầu liên quan tới một người (gửi hoặc nhận). */
    @Query("""
            SELECT e FROM ExchangeRequest e
            WHERE e.requester.id = :userId OR e.owner.id = :userId
            ORDER BY e.createdAt DESC
            """)
    List<ExchangeRequest> findAllInvolving(@Param("userId") Long userId);

    /** Yêu cầu người khác gửi ĐẾN mình (hộp thư đến). */
    List<ExchangeRequest> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    /** Yêu cầu mình đã gửi đi. */
    List<ExchangeRequest> findByRequesterIdOrderByCreatedAtDesc(Long requesterId);

    long countByStatus(ExchangeStatus status);

    long countByOwnerIdAndStatus(Long ownerId, ExchangeStatus status);

    /** Kiểm tra đã có yêu cầu đang chờ giữa hai người cho cùng sản phẩm chưa (chống spam). */
    @Query("""
            SELECT COUNT(e) FROM ExchangeRequest e
            WHERE e.requester.id = :requesterId AND e.targetProduct.id = :productId
              AND e.status IN (com.vietmarket.entity.ExchangeStatus.PENDING,
                               com.vietmarket.entity.ExchangeStatus.NEGOTIATING,
                               com.vietmarket.entity.ExchangeStatus.ACCEPTED)
            """)
    long countActiveRequest(@Param("requesterId") Long requesterId, @Param("productId") Long productId);

    /**
     * Dùng khi xóa sản phẩm: tìm mọi yêu cầu trao đổi có tham chiếu tới sản phẩm đó
     * (là sản phẩm đích hoặc sản phẩm đem đổi). Phải dọn trước khi xóa sản phẩm,
     * nếu không MySQL báo lỗi khóa ngoại.
     */
    @Query("""
            SELECT e FROM ExchangeRequest e
            WHERE e.targetProduct.id = :productId OR e.offeredProduct.id = :productId
            """)
    List<ExchangeRequest> findAllReferencingProduct(@Param("productId") Long productId);

    /** Xóa một yêu cầu trao đổi theo id (dùng sau khi đã dọn exchange_items). */
    @Modifying
    @Query("DELETE FROM ExchangeRequest e WHERE e.id = :id")
    int deleteByIdDirect(@Param("id") Long id);

    @Query("""
            SELECT e FROM ExchangeRequest e
            WHERE (:kw IS NULL OR :kw = ''
                   OR LOWER(e.code) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(e.requester.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(e.requester.email) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(e.owner.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(e.owner.email) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(e.targetProduct.name) LIKE LOWER(CONCAT('%', :kw, '%')))
              AND (:status IS NULL OR e.status = :status)
            ORDER BY e.createdAt DESC
            """)
    Page<ExchangeRequest> adminSearch(@Param("kw") String kw,
                                      @Param("status") ExchangeStatus status,
                                      Pageable pageable);
}
