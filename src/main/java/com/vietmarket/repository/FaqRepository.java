package com.vietmarket.repository;

import com.vietmarket.entity.Faq;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FaqRepository extends JpaRepository<Faq, Long> {

    long countByActiveTrueAndStatus(String status);

    List<Faq> findByActiveTrueAndStatusOrderBySortOrderAsc(String status);

    List<Faq> findAllByOrderBySortOrderAsc();

    long countByStatus(String status);

    @Query("""
            SELECT f FROM Faq f
            WHERE (:kw IS NULL OR :kw = ''
                   OR LOWER(f.question) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(f.answer) LIKE LOWER(CONCAT('%', :kw, '%')))
            ORDER BY f.sortOrder ASC, f.id ASC
            """)
    List<Faq> search(@Param("kw") String kw);
}
