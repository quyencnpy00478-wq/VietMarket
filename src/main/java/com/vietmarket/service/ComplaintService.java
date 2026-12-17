package com.vietmarket.service;

import com.vietmarket.dto.ComplaintForm;
import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Nghiệp vụ khiếu nại / tranh chấp.
 * CSKH tiếp nhận, thu thập chứng cứ, ghi nhận ý kiến hai bên, đề xuất phương án;
 * vượt quyền hạn thì chuyển Admin; mọi bước đều lưu lịch sử qua "resolution" + updated_at.
 */
@Service
@RequiredArgsConstructor
public class ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final NotificationService notificationService;

    @Transactional
    public Complaint create(ComplaintForm form, User complainant) {
        Complaint c = new Complaint();
        c.setCode(generateCode());
        c.setComplainant(complainant);
        c.setSubject(form.getSubject().trim());
        c.setDescription(form.getDescription().trim());
        c.setComplainantStatement(form.getDescription().trim());
        c.setType(parseType(form.getType()));
        c.setStatus(ComplaintStatus.NEW);

        String accusedEmail = form.getAccusedEmail();
        if (accusedEmail != null && !accusedEmail.isBlank()) {
            User accused = userRepository.findByEmail(accusedEmail.trim().toLowerCase(Locale.ROOT))
                    .orElseThrow(() -> new BusinessException("Không tìm thấy tài khoản bị khiếu nại: " + accusedEmail));
            if (accused.getId().equals(complainant.getId())) {
                throw new BusinessException("Bạn không thể tự khiếu nại chính mình");
            }
            c.setAccused(accused);
        }

        String orderCode = form.getOrderCode();
        if (orderCode != null && !orderCode.isBlank()) {
            Order order = orderRepository.findByCode(orderCode.trim())
                    .orElseThrow(() -> new BusinessException("Không tìm thấy đơn hàng có mã " + orderCode));
            c.setOrder(order);
            // Bổ sung bên bị khiếu nại nếu chưa có: người còn lại của đơn
            if (c.getAccused() == null) {
                User other = order.getBuyer().getId().equals(complainant.getId())
                        ? order.getSeller() : order.getBuyer();
                c.setAccused(other);
            }
        }

        Complaint saved = complaintRepository.save(c);
        if (saved.getAccused() != null) {
            notificationService.push(saved.getAccused(),
                    "Bạn có khiếu nại mới " + saved.getCode(),
                    saved.getSubject(), "/cs/complaints/" + saved.getId());
        }
        return saved;
    }

    public Complaint findById(Long id) {
        return complaintRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy khiếu nại"));
    }

    public Page<Complaint> search(String kw, ComplaintStatus status, String type, Pageable pageable) {
        return complaintRepository.search(kw == null || kw.isBlank() ? null : kw.trim(),
                status, type == null || type.isBlank() ? null : type, pageable);
    }

    public List<Complaint> recent() {
        return complaintRepository.findTop10ByOrderByCreatedAtDesc();
    }

    public long countByStatus(ComplaintStatus s) {
        return complaintRepository.countByStatus(s);
    }

    public long countAll() {
        return complaintRepository.count();
    }

    /** Cập nhật trạng thái xử lý và ghi nhận ý kiến các bên. */
    @Transactional
    public Complaint update(Long id, ComplaintStatus status, String accusedStatement,
                            String resolution, User actor) {
        Complaint c = findById(id);
        if (status != null) {
            if (c.getStatus() == ComplaintStatus.CLOSED && status != ComplaintStatus.CLOSED) {
                throw new BusinessException("Khiếu nại đã đóng, không thể mở lại");
            }
            c.setStatus(status);
            if (status == ComplaintStatus.CLOSED || status == ComplaintStatus.RESOLVED) {
                c.setClosedAt(java.time.LocalDateTime.now());
            }
        }
        if (accusedStatement != null && !accusedStatement.isBlank()) {
            c.setAccusedStatement(accusedStatement.trim());
        }
        if (resolution != null && !resolution.isBlank()) {
            c.setResolution(resolution.trim());
        }
        if (c.getHandledBy() == null) {
            c.setHandledBy(actor);
        }
        return complaintRepository.save(c);
    }

    /** Chuyển Admin khi vượt quyền hạn (ví dụ cần khóa tài khoản). */
    @Transactional
    public Complaint escalate(Long id, User actor, String reason) {
        Complaint c = findById(id);
        if (reason == null || reason.isBlank()) {
            throw new BusinessException("Vui lòng ghi rõ lý do chuyển quản trị viên");
        }
        c.setStatus(ComplaintStatus.ESCALATED);
        c.setEscalatedAt(java.time.LocalDateTime.now());
        c.setResolution((c.getResolution() == null ? "" : c.getResolution() + "\n") + "[Chuyển Admin] " + reason.trim());

        List<User> admins = userRepository.findByRoleName("ADMIN");
        if (!admins.isEmpty()) {
            c.setEscalatedTo(admins.get(0));
            for (User admin : admins) {
                notificationService.push(admin, "Khiếu nại " + c.getCode() + " cần Admin xử lý",
                        reason.trim(), "/admin/complaints/" + c.getId());
            }
        }
        if (c.getHandledBy() == null) {
            c.setHandledBy(actor);
        }
        return complaintRepository.save(c);
    }

    /** Danh sách khiếu nại của một người (dùng ở trang khách hàng). */
    public List<Complaint> ofUser(Long userId) {
        List<Complaint> list = new java.util.ArrayList<>(complaintRepository.findByComplainantIdOrderByCreatedAtDesc(userId));
        return list;
    }

    /** Các khiếu nại mà người này bị khiếu nại. */
    public List<Complaint> againstUser(Long userId) {
        return complaintRepository.findByAccusedIdOrderByCreatedAtDesc(userId);
    }

    public static String parseType(String raw) {
        if (raw == null || raw.isBlank()) {
            return Complaint.TYPE_OTHER;
        }
        String t = raw.trim().toUpperCase(Locale.ROOT);
        return switch (t) {
            case Complaint.TYPE_SELLER, Complaint.TYPE_BUYER, Complaint.TYPE_PRODUCT,
                 Complaint.TYPE_PAYMENT, Complaint.TYPE_OTHER -> t;
            default -> throw new BusinessException("Loại khiếu nại không hợp lệ");
        };
    }

    private String generateCode() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String rand = UUID.randomUUID().toString().replace("-", "").substring(0, 4).toUpperCase(Locale.ROOT);
        return "CP" + date + rand;
    }
}
