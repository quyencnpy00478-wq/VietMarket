package com.vietmarket.service;

import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Nghiệp vụ quản lý khách hàng dành cho CSKH.
 *
 * Tái sử dụng hoàn toàn các bảng hiện có (users, orders, complaints, support_tickets)
 * và chỉ thêm bảng customer_notes cho ghi chú chăm sóc.
 */
@Service
@RequiredArgsConstructor
public class CustomerCareService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final ComplaintRepository complaintRepository;
    private final SupportTicketRepository ticketRepository;
    private final CustomerNoteRepository noteRepository;
    private final ReturnRequestRepository returnRepository;

    /** Tìm kiếm khách hàng (chỉ USER/SELLER, không lẫn nhân viên nội bộ). */
    public Page<User> search(String kw, String roleName, Pageable pageable) {
        String role = "CUSTOMER";
        return userRepository.adminSearch(kw == null || kw.isBlank() ? null : kw.trim(),
                role, null, pageable);
    }

    public User findById(Long id) {
        return userRepository.findById(id).filter(user -> "CUSTOMER".equals(user.getRole().getName()))
                .orElseThrow(() -> new NotFoundException("Không tìm thấy khách hàng"));
    }

    /** Lịch sử mua hàng (đơn khách đứng vai trò người mua). */
    public List<Order> purchaseHistory(Long customerId) {
        return orderRepository.findByBuyerIdOrderByCreatedAtDesc(customerId);
    }

    /** Lịch sử bán hàng (nếu khách cũng là người bán). */
    public List<Order> salesHistory(Long customerId) {
        return orderRepository.findBySellerIdOrderByCreatedAtDesc(customerId);
    }

    /** Lịch sử khiếu nại: vừa là người khiếu nại vừa là bên bị khiếu nại. */
    public List<Complaint> complaintHistory(Long customerId) {
        List<Complaint> all = new ArrayList<>(complaintRepository.findByComplainantIdOrderByCreatedAtDesc(customerId));
        for (Complaint c : complaintRepository.findByAccusedIdOrderByCreatedAtDesc(customerId)) {
            if (all.stream().noneMatch(x -> x.getId().equals(c.getId()))) {
                all.add(c);
            }
        }
        all.sort((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()));
        return all;
    }

    /** Lịch sử hỗ trợ (ticket). */
    public List<SupportTicket> supportHistory(Long customerId) {
        return ticketRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    /** Lịch sử đổi trả. */
    public List<ReturnRequest> returnHistory(Long customerId) {
        return returnRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    /** Ghi chú chăm sóc của khách. */
    public List<CustomerNote> notes(Long customerId) {
        return noteRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    /** Thêm ghi chú chăm sóc. */
    @Transactional
    public CustomerNote addNote(Long customerId, User staff, String note) {
        if (note == null || note.isBlank()) {
            throw new BusinessException("Nội dung ghi chú không được để trống");
        }
        String clean = note.trim();
        if (clean.length() > 1000) {
            throw new BusinessException("Ghi chú tối đa 1000 ký tự");
        }
        CustomerNote n = new CustomerNote();
        n.setCustomer(findById(customerId));
        n.setStaff(staff);
        n.setNote(clean);
        return noteRepository.save(n);
    }

    /** Tổng hợp số liệu nhanh của một khách để hiển thị ở đầu hồ sơ. */
    public java.util.Map<String, Object> summary(Long customerId) {
        java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
        List<Order> purchases = purchaseHistory(customerId);
        m.put("orderCount", purchases.size());
        m.put("totalSpent", purchases.stream()
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED)
                .map(Order::getGrandTotal)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        m.put("ticketCount", ticketRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).size());
        m.put("complaintCount", complaintHistory(customerId).size());
        m.put("returnCount", returnRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).size());
        return m;
    }

    /** Danh sách khách hàng mới nhất (trang chủ quản lý khách). */
    public List<User> recentCustomers(int limit) {
        return userRepository.adminSearch(null, null, null, PageRequest.of(0, limit)).getContent();
    }
}
