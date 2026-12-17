package com.vietmarket.repository;

import com.vietmarket.entity.SupportTicket;
import com.vietmarket.entity.TicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {

    long countByStatusIn(List<TicketStatus> statuses);
    long countByAssignedToIsNullAndStatus(TicketStatus status);
    long countByAssignedToIdAndStatusIn(Long staffId, List<TicketStatus> statuses);

    boolean existsByProductId(Long productId);


    Optional<SupportTicket> findByCode(String code);

    long countByStatus(TicketStatus status);

    long countByAssignedToId(Long staffId);

    long countByAssignedToIdAndStatus(Long staffId, TicketStatus status);

    List<SupportTicket> findTop10ByOrderByCreatedAtDesc();

    List<SupportTicket> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<SupportTicket> findByAssignedToIdOrderByCreatedAtDesc(Long staffId);

    /** Ticket đã quá hạn xử lý (còn mở và dueAt < now). */
    @Query("""
            SELECT COUNT(t) FROM SupportTicket t
            WHERE t.status NOT IN (com.vietmarket.entity.TicketStatus.RESOLVED,
                                   com.vietmarket.entity.TicketStatus.CLOSED)
              AND t.dueAt IS NOT NULL AND t.dueAt < :now
            """)
    long countOverdue(@Param("now") LocalDateTime now);

    /** Số ticket tạo trong khoảng thời gian (dùng vẽ biểu đồ theo ngày/tháng). */
    long countByCreatedAtBetween(LocalDateTime from, LocalDateTime to);

    /** Điểm hài lòng trung bình của các ticket đã được khách đánh giá. */
    @Query("SELECT AVG(t.satisfactionRating) FROM SupportTicket t WHERE t.satisfactionRating IS NOT NULL")
    Double avgSatisfaction();

    /** Đếm số ticket có đánh giá hài lòng. */
    @Query("SELECT COUNT(t) FROM SupportTicket t WHERE t.satisfactionRating IS NOT NULL")
    long countRated();

    /** Đếm theo mức sao để vẽ biểu đồ phân bố. */
    @Query("SELECT t.satisfactionRating, COUNT(t) FROM SupportTicket t WHERE t.satisfactionRating IS NOT NULL GROUP BY t.satisfactionRating")
    List<Object[]> satisfactionDistribution();

    /** Số ticket mỗi ngày trong khoảng (native - dùng cho biểu đồ 14 ngày gần nhất). */
    @Query(value = """
            SELECT DATE(created_at) AS d, COUNT(*) AS n
            FROM support_tickets
            WHERE created_at >= :from
            GROUP BY DATE(created_at)
            ORDER BY d
            """, nativeQuery = true)
    List<Object[]> countByDaySince(@Param("from") LocalDateTime from);

    /** Số ticket mỗi tháng trong năm hiện tại. */
    @Query(value = """
            SELECT MONTH(created_at) AS m, COUNT(*) AS n
            FROM support_tickets
            WHERE YEAR(created_at) = YEAR(CURDATE())
            GROUP BY MONTH(created_at)
            ORDER BY m
            """, nativeQuery = true)
    List<Object[]> countByMonthThisYear();

    /** Đếm theo loại yêu cầu (để vẽ thống kê). */
    @Query("SELECT t.category.name, COUNT(t) FROM SupportTicket t GROUP BY t.category.name, t.category.sortOrder ORDER BY t.category.sortOrder")
    List<Object[]> countByCategory();

    /** Tìm kiếm + lọc cho danh sách CSKH. */
    @Query("""
            SELECT t FROM SupportTicket t
            WHERE (:kw IS NULL OR :kw = ''
                   OR LOWER(t.code) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(t.subject) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(t.customer.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(t.customer.email) LIKE LOWER(CONCAT('%', :kw, '%')))
              AND (:status IS NULL OR t.status = :status)
              AND (:categoryId IS NULL OR t.category.id = :categoryId)
              AND (:assignedId IS NULL OR t.assignedTo.id = :assignedId)
            ORDER BY t.createdAt DESC
            """)
    Page<SupportTicket> search(@Param("kw") String kw,
                               @Param("status") TicketStatus status,
                               @Param("categoryId") Long categoryId,
                               @Param("assignedId") Long assignedId,
                               Pageable pageable);

    /** Thời gian xử lý trung bình (giờ) của các ticket đã giải quyết. */
    @Query(value = """
            SELECT AVG(TIMESTAMPDIFF(HOUR, created_at, resolved_at))
            FROM support_tickets WHERE resolved_at IS NOT NULL
            """, nativeQuery = true)
    Double avgResolutionHours();

    /** Đếm ticket theo trạng thái trong khoảng thời gian. */
    @Query("SELECT COUNT(t) FROM SupportTicket t WHERE t.status = :status AND t.createdAt BETWEEN :from AND :to")
    long countByStatusBetween(@Param("status") TicketStatus status,
                              @Param("from") LocalDateTime from,
                              @Param("to") LocalDateTime to);

    /** Đếm ticket của một nhân viên đã giải quyết (dùng đánh giá nhân viên CSKH). */
    @Query("""
            SELECT t.assignedTo.fullName, COUNT(t) FROM SupportTicket t
            WHERE t.assignedTo IS NOT NULL AND t.status IN (com.vietmarket.entity.TicketStatus.RESOLVED,
                                                            com.vietmarket.entity.TicketStatus.CLOSED)
            GROUP BY t.assignedTo.id, t.assignedTo.fullName
            ORDER BY COUNT(t) DESC
            """)
    List<Object[]> staffPerformance();

    /** Điểm hài lòng trung bình theo từng nhân viên. */
    @Query("""
            SELECT t.assignedTo.fullName, AVG(t.satisfactionRating), COUNT(t) FROM SupportTicket t
            WHERE t.assignedTo IS NOT NULL AND t.satisfactionRating IS NOT NULL
            GROUP BY t.assignedTo.id, t.assignedTo.fullName
            ORDER BY AVG(t.satisfactionRating) DESC
            """)
    List<Object[]> staffSatisfaction();
    @Query("""
            SELECT t.assignedTo.id, t.assignedTo.fullName,
                   SUM(CASE WHEN t.status IN (com.vietmarket.entity.TicketStatus.RESOLVED,
                       com.vietmarket.entity.TicketStatus.CLOSED) THEN 0 ELSE 1 END),
                   SUM(CASE WHEN t.status IN (com.vietmarket.entity.TicketStatus.RESOLVED,
                       com.vietmarket.entity.TicketStatus.CLOSED) THEN 1 ELSE 0 END),
                   AVG(t.satisfactionRating), COUNT(t.satisfactionRating)
            FROM SupportTicket t
            WHERE t.assignedTo IS NOT NULL
            GROUP BY t.assignedTo.id, t.assignedTo.fullName
            ORDER BY t.assignedTo.fullName, t.assignedTo.id
            """)
    List<Object[]> staffMetrics();
}
