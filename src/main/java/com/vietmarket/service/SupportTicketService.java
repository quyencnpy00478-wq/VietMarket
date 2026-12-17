package com.vietmarket.service;

import com.vietmarket.dto.TicketForm;
import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Nghiệp vụ yêu cầu hỗ trợ (ticket) dành cho nhân viên CSKH.
 *
 * MỌI thay đổi trạng thái / phân công đều được ghi vào ticket_history
 * để đáp ứng yêu cầu "mọi thay đổi trạng thái phải được lưu lịch sử".
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SupportTicketService {

    private final SupportTicketRepository ticketRepository;
    private final TicketCategoryRepository categoryRepository;
    private final TicketMessageRepository messageRepository;
    private final TicketAttachmentRepository attachmentRepository;
    private final TicketAssignmentRepository assignmentRepository;
    private final TicketHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final NotificationService notificationService;

    // ==================== TẠO / ĐỌC ====================

    /**
     * Tạo ticket mới.
     * @param customer khách hàng gặp vấn đề
     * @param form dữ liệu form
     * @param createdBy người tạo (CSKH tạo hộ => ghi "tạo bởi nhân viên")
     */
    @Transactional
    public SupportTicket create(User customer, TicketForm form, User createdBy) {
        if (customer == null) {
            throw new BusinessException("Không xác định được khách hàng của yêu cầu");
        }
        TicketCategory category = categoryRepository.findByCode(form.getCategoryCode())
                .orElseThrow(() -> new BusinessException("Loại yêu cầu không hợp lệ"));

        SupportTicket ticket = new SupportTicket();
        ticket.setCode(generateCode());
        ticket.setCustomer(customer);
        ticket.setCategory(category);
        ticket.setSubject(form.getSubject().trim());
        ticket.setDescription(trimOrNull(form.getDescription()));
        ticket.setPriority(parsePriority(form.getPriority()));
        ticket.setStatus(TicketStatus.NEW);

        String orderCode = trimOrNull(form.getOrderCode());
        boolean selfService = customer.getId().equals(createdBy.getId());
        if (selfService && orderCode == null) {
            throw new BusinessException("Vui lòng nhập mã đơn hàng.");
        }
        if (orderCode != null) {
            Order order = orderRepository.findByCode(orderCode)
                    .orElseThrow(() -> new BusinessException("Không tìm thấy đơn hàng có mã " + orderCode));
            if (selfService && !order.getBuyer().getId().equals(customer.getId())
                    && !order.getSeller().getId().equals(customer.getId())) {
                throw new BusinessException("Không tìm thấy đơn hàng liên quan trong tài khoản của bạn.");
            }
            ticket.setOrder(order);
            if (order.getDetails() != null && !order.getDetails().isEmpty()) {
                ticket.setProduct(order.getDetails().get(0).getProduct());
            }
        }

        SupportTicket saved = ticketRepository.save(ticket);
        writeHistory(saved, createdBy, "CREATED", null, TicketStatus.NEW.name(),
                "Tạo yêu cầu hỗ trợ loại: " + category.getName());
        return saved;
    }

    public SupportTicket findById(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy yêu cầu hỗ trợ"));
    }

    public SupportTicket findByCode(String code) {
        return ticketRepository.findByCode(code)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy yêu cầu hỗ trợ có mã " + code));
    }

    public Page<SupportTicket> search(String kw, TicketStatus status, Long categoryId,
                                      Long assignedId, Pageable pageable) {
        return ticketRepository.search(trimOrNull(kw), status, categoryId, assignedId, pageable);
    }

    public List<TicketCategory> allCategories() {
        return categoryRepository.findByActiveTrueOrderBySortOrderAsc();
    }

    public List<TicketMessage> messagesOf(Long ticketId) {
        return messageRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);
    }

    public List<TicketHistory> historyOf(Long ticketId) {
        return historyRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);
    }

    public List<TicketAssignment> assignmentsOf(Long ticketId) {
        return assignmentRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);
    }

    public List<TicketAttachment> attachmentsOf(Long ticketId) {
        return attachmentRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);
    }

    // ==================== TIẾP NHẬN / PHÂN CÔNG ====================

    /**
     * Nhân viên tự tiếp nhận ticket: gán cho chính mình và chuyển sang IN_PROGRESS.
     * Không cho tiếp nhận ticket đã đóng/giải quyết.
     */
    @Transactional
    public SupportTicket take(Long ticketId, User staff) {
        SupportTicket t = findById(ticketId);
        if (t.getStatus().isFinished()) {
            throw new BusinessException("Yêu cầu này đã " + t.getStatus().getLabel()
                    + ", không thể tiếp nhận lại");
        }
        if (t.getAssignedTo() != null && !t.getAssignedTo().getId().equals(staff.getId())) {
            throw new BusinessException("Yêu cầu đang do " + t.getAssignedTo().getFullName()
                    + " phụ trách. Cần quản trị viên phân công lại.");
        }
        TicketStatus old = t.getStatus();
        t.setAssignedTo(staff);
        t.setStatus(TicketStatus.IN_PROGRESS);
        ticketRepository.save(t);

        TicketAssignment a = new TicketAssignment();
        a.setTicket(t);
        a.setAssignedTo(staff);
        a.setAssignedBy(staff);
        a.setNote("Nhân viên tự tiếp nhận");
        assignmentRepository.save(a);

        writeHistory(t, staff, "TAKEN", old.name(), TicketStatus.IN_PROGRESS.name(),
                staff.getFullName() + " tiếp nhận xử lý");
        return t;
    }

    /** Phân công ticket cho một nhân viên CSKH (hoặc admin phân công). */
    @Transactional
    public SupportTicket assign(Long ticketId, Long staffId, User actor, String note) {
        SupportTicket t = findById(ticketId);
        if (t.getStatus().isFinished()) {
            throw new BusinessException("Yêu cầu đã kết thúc, không thể phân công");
        }
        User staff = userRepository.findById(staffId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân viên cần phân công"));
        String role = staff.getRole() == null ? "" : staff.getRole().getName();
        if (!"CUSTOMER_SERVICE".equals(role) && !"ADMIN".equals(role)) {
            throw new BusinessException("Tài khoản này không phải nhân viên chăm sóc khách hàng");
        }

        TicketStatus old = t.getStatus();
        t.setAssignedTo(staff);
        if (t.getStatus() == TicketStatus.NEW) {
            t.setStatus(TicketStatus.ASSIGNED);
        }
        ticketRepository.save(t);

        TicketAssignment a = new TicketAssignment();
        a.setTicket(t);
        a.setAssignedTo(staff);
        a.setAssignedBy(actor);
        a.setNote(trimOrNull(note));
        assignmentRepository.save(a);

        writeHistory(t, actor, "ASSIGNED", old.name(), t.getStatus().name(),
                "Phân công cho " + staff.getFullName());

        notificationService.push(staff, "Bạn được phân công yêu cầu " + t.getCode(),
                t.getSubject(), "/cs/tickets/" + t.getId());
        return t;
    }

    // ==================== TRẠNG THÁI ====================

    /**
     * Đổi trạng thái ticket. Mọi thay đổi đều ghi lịch sử.
     * Khi chuyển sang RESOLVED/CLOSED thì lưu mốc thời gian tương ứng.
     */
    @Transactional
    public SupportTicket changeStatus(Long ticketId, TicketStatus newStatus, User actor, String note) {
        SupportTicket t = findById(ticketId);
        if (newStatus == null) {
            throw new BusinessException("Trạng thái mới không hợp lệ");
        }
        TicketStatus old = t.getStatus();
        if (old == newStatus) {
            throw new BusinessException("Yêu cầu đang ở trạng thái \"" + newStatus.getLabel() + "\" rồi");
        }
        if ((old == TicketStatus.CLOSED) && newStatus != TicketStatus.CLOSED) {
            throw new BusinessException("Yêu cầu đã đóng, không thể mở lại");
        }

        t.setStatus(newStatus);
        LocalDateTime now = LocalDateTime.now();
        if (newStatus == TicketStatus.RESOLVED && t.getResolvedAt() == null) {
            t.setResolvedAt(now);
        }
        if (newStatus == TicketStatus.CLOSED) {
            t.setClosedAt(now);
            if (t.getResolvedAt() == null) {
                t.setResolvedAt(now);
            }
        }
        ticketRepository.save(t);

        writeHistory(t, actor, "STATUS_CHANGED", old.name(), newStatus.name(), trimOrNull(note));

        // Thông báo cho khách khi có tiến triển đáng chú ý
        if (newStatus == TicketStatus.RESOLVED || newStatus == TicketStatus.WAITING_CUSTOMER) {
            notificationService.push(t.getCustomer(),
                    "Yêu cầu " + t.getCode() + " cập nhật",
                    "Trạng thái mới: " + newStatus.getLabel(),
                    "/support/" + t.getId());
        }
        return t;
    }

    /** Chuyển Admin (vượt quyền hạn CSKH). */
    @Transactional
    public SupportTicket escalate(Long ticketId, User actor, String reason) {
        SupportTicket t = findById(ticketId);
        TicketStatus old = t.getStatus();
        t.setStatus(TicketStatus.ESCALATED);
        ticketRepository.save(t);
        writeHistory(t, actor, "ESCALATED", old.name(), TicketStatus.ESCALATED.name(),
                trimOrNull(reason) == null ? "Chuyển quản trị viên xử lý" : reason);

        List<User> admins = userRepository.findByRoleName("ADMIN");
        for (User admin : admins) {
            notificationService.push(admin, "Yêu cầu " + t.getCode() + " cần Admin xử lý",
                    trimOrNull(reason) == null ? t.getSubject() : reason,
                    "/admin/tickets/" + t.getId());
        }
        return t;
    }

    // ==================== TRAO ĐỔI / GHI CHÚ ====================

    /**
     * Thêm tin nhắn trao đổi hoặc ghi chú nội bộ.
     * Ghi chú nội bộ KHÔNG hiển thị cho khách hàng.
     */
    @Transactional
    public TicketMessage addMessage(Long ticketId, User sender, String content, boolean internalNote) {
        SupportTicket t = findById(ticketId);
        String clean = trimOrNull(content);
        if (clean == null) {
            throw new BusinessException("Nội dung không được để trống");
        }
        if (clean.length() > 4000) {
            throw new BusinessException("Nội dung tối đa 4000 ký tự");
        }
        TicketMessage m = new TicketMessage();
        m.setTicket(t);
        m.setSender(sender);
        m.setContent(clean);
        m.setInternalNote(internalNote);
        TicketMessage saved = messageRepository.save(m);

        // Ghi lịch sử cho cả ghi chú nội bộ (yêu cầu: mọi thao tác đều lưu lịch sử)
        writeHistory(t, sender, internalNote ? "NOTE_ADDED" : "REPLIED", null, null,
                internalNote ? "Ghi chú nội bộ" : "Phản hồi khách hàng");

        if (!internalNote) {
            boolean customerReply = t.getCustomer().getId().equals(sender.getId());
            notificationService.push(customerReply ? t.getAssignedTo() : t.getCustomer(),
                    "Phản hồi mới cho yêu cầu " + t.getCode(),
                    clean.length() > 120 ? clean.substring(0, 120) + "..." : clean,
                    (customerReply ? "/cs/tickets/" : "/support/") + t.getId());
        }
        return saved;
    }

    /** Đính kèm tệp minh chứng. */
    @Transactional
    public TicketAttachment addAttachment(Long ticketId, User uploader, String fileUrl,
                                          String fileName, String contentType) {
        SupportTicket t = findById(ticketId);
        TicketAttachment a = new TicketAttachment();
        a.setTicket(t);
        a.setUploadedBy(uploader);
        a.setFileUrl(fileUrl);
        a.setFileName(fileName);
        a.setContentType(contentType);
        TicketAttachment saved = attachmentRepository.save(a);
        writeHistory(t, uploader, "ATTACHMENT_ADDED", null, null,
                "Đính kèm tệp: " + (fileName == null ? fileUrl : fileName));
        return saved;
    }

    // ==================== THỐNG KÊ ====================

    public long countAll() {
        return ticketRepository.count();
    }

    public long countByStatus(TicketStatus s) {
        return ticketRepository.countByStatus(s);
    }

    public long countOpen() {
        long total = ticketRepository.count();
        long finished = ticketRepository.countByStatus(TicketStatus.RESOLVED)
                + ticketRepository.countByStatus(TicketStatus.CLOSED);
        return total - finished;
    }

    public long countOverdue() {
        return ticketRepository.countOverdue(LocalDateTime.now());
    }

    public Double avgSatisfaction() {
        return ticketRepository.avgSatisfaction();
    }

    public long countRated() {
        return ticketRepository.countRated();
    }

    public List<Object[]> satisfactionDistribution() {
        return ticketRepository.satisfactionDistribution();
    }

    public Map<String, Long> last14Days() {
        Map<String, Long> result = new LinkedHashMap<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM");
        for (int i = 13; i >= 0; i--) {
            result.put(LocalDate.now().minusDays(i).format(fmt), 0L);
        }
        LocalDateTime from = LocalDate.now().minusDays(13).atStartOfDay();
        for (Object[] row : ticketRepository.countByDaySince(from)) {
            Object d = row[0];
            LocalDate day;
            if (d instanceof java.sql.Date sqlDate) {
                day = sqlDate.toLocalDate();
            } else if (d instanceof LocalDate localDate) {
                day = localDate;
            } else if (d instanceof LocalDateTime ldt) {
                day = ldt.toLocalDate();
            } else {
                continue;
            }
            String key = day.format(fmt);
            if (result.containsKey(key)) {
                result.put(key, ((Number) row[1]).longValue());
            }
        }
        return result;
    }

    public Map<String, Long> monthsThisYear() {
        Map<String, Long> result = new LinkedHashMap<>();
        for (int i = 1; i <= 12; i++) {
            result.put("T" + i, 0L);
        }
        for (Object[] row : ticketRepository.countByMonthThisYear()) {
            int month = ((Number) row[0]).intValue();
            result.put("T" + month, ((Number) row[1]).longValue());
        }
        return result;
    }

    public List<Object[]> countByCategory() {
        return ticketRepository.countByCategory();
    }

    public Double avgResolutionHours() {
        return ticketRepository.avgResolutionHours();
    }

    public record StaffMetrics(long id, String name, long open, long resolved, Double rating, long ratings) {}

    public List<StaffMetrics> staffMetrics() {
        return ticketRepository.staffMetrics().stream()
                .map(row -> new StaffMetrics((Long) row[0], (String) row[1], (Long) row[2],
                        (Long) row[3], (Double) row[4], (Long) row[5]))
                .toList();
    }

    public List<Object[]> staffPerformance() {
        return ticketRepository.staffPerformance();
    }

    public List<Object[]> staffSatisfaction() {
        return ticketRepository.staffSatisfaction();
    }

    /** Tỷ lệ xử lý thành công (%) = (RESOLVED + CLOSED) / tổng * 100. */
    public double successRate() {
        long total = ticketRepository.count();
        if (total == 0) {
            return 0.0;
        }
        long done = ticketRepository.countByStatus(TicketStatus.RESOLVED)
                + ticketRepository.countByStatus(TicketStatus.CLOSED);
        return Math.round(done * 10000.0 / total) / 100.0;
    }

    /** Danh sách nhân viên CSKH (để chọn khi phân công). */
    public List<User> csStaff() {
        List<User> list = new ArrayList<>(userRepository.findByRoleName("CUSTOMER_SERVICE"));
        list.addAll(userRepository.findByRoleName("ADMIN"));
        return list;
    }

    // ==================== NỘI BỘ ====================

    private void writeHistory(SupportTicket ticket, User actor, String action,
                              String from, String to, String note) {
        TicketHistory h = new TicketHistory();
        h.setTicket(ticket);
        h.setActor(actor);
        h.setAction(action);
        h.setFromValue(from);
        h.setToValue(to);
        h.setNote(note != null && note.length() > 1000 ? note.substring(0, 1000) : note);
        historyRepository.save(h);
    }

    public static TicketPriority parsePriority(String raw) {
        if (raw == null || raw.isBlank()) {
            return TicketPriority.NORMAL;
        }
        try {
            return TicketPriority.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Mức độ ưu tiên không hợp lệ");
        }
    }

    /** Sinh mã ticket: TK + yyyyMMdd + 4 ký tự ngẫu nhiên (giống kiểu mã đơn hàng). */
    private String generateCode() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String rand = UUID.randomUUID().toString().replace("-", "").substring(0, 4).toUpperCase(Locale.ROOT);
        return "TK" + date + rand;
    }

    private String trimOrNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
