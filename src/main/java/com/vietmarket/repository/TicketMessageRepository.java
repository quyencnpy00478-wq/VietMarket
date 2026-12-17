package com.vietmarket.repository;

import com.vietmarket.entity.TicketMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketMessageRepository extends JpaRepository<TicketMessage, Long> {

    List<TicketMessage> findByTicketIdOrderByCreatedAtAsc(Long ticketId);

    /** Chỉ tin nhắn khách hàng nhìn thấy (bỏ ghi chú nội bộ). */
    List<TicketMessage> findByTicketIdAndInternalNoteFalseOrderByCreatedAtAsc(Long ticketId);
}
