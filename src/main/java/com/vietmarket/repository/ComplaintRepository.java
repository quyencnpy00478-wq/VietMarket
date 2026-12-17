package com.vietmarket.repository;

import com.vietmarket.entity.Complaint;
import com.vietmarket.entity.ComplaintStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    long countByStatusIn(List<ComplaintStatus> statuses);

    Optional<Complaint> findByCode(String code);

    long countByStatus(ComplaintStatus status);

    List<Complaint> findByComplainantIdOrderByCreatedAtDesc(Long complainantId);

    List<Complaint> findByAccusedIdOrderByCreatedAtDesc(Long accusedId);

    List<Complaint> findTop10ByOrderByCreatedAtDesc();

    @Query("""
            SELECT c FROM Complaint c
            WHERE (:kw IS NULL OR :kw = ''
                   OR LOWER(c.code) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(c.subject) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(c.complainant.fullName) LIKE LOWER(CONCAT('%', :kw, '%')))
              AND (:status IS NULL OR c.status = :status)
              AND (:type IS NULL OR :type = '' OR c.type = :type)
            ORDER BY c.createdAt DESC
            """)
    Page<Complaint> search(@Param("kw") String kw,
                           @Param("status") ComplaintStatus status,
                           @Param("type") String type,
                           Pageable pageable);

    @Query("SELECT COUNT(c) FROM Complaint c WHERE c.createdAt BETWEEN :from AND :to")
    long countBetween(@Param("from") java.time.LocalDateTime from, @Param("to") java.time.LocalDateTime to);
}
