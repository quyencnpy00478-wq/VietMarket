package com.vietmarket.repository;

import com.vietmarket.entity.TicketCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TicketCategoryRepository extends JpaRepository<TicketCategory, Long> {

    Optional<TicketCategory> findByCode(String code);

    List<TicketCategory> findByActiveTrueOrderBySortOrderAsc();

    List<TicketCategory> findAllByOrderBySortOrderAsc();
}
