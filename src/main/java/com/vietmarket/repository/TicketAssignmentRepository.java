package com.vietmarket.repository;

import com.vietmarket.entity.TicketAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketAssignmentRepository extends JpaRepository<TicketAssignment, Long> {

    List<TicketAssignment> findByTicketIdOrderByCreatedAtAsc(Long ticketId);
}
