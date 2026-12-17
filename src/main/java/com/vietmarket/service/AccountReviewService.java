package com.vietmarket.service;

import com.vietmarket.entity.AccountStatus;
import com.vietmarket.entity.User;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccountReviewService {
    private final UserRepository users;
    private final AdminAuditService audit;
    private final CustomerCareService customerCare;

    @Transactional
    public void recommendSuspension(User staff, Long id, String reason) {
        if (!staff.isCustomerService()) throw new ForbiddenException("Chỉ CSKH được gửi đề xuất.");
        User customer = users.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy khách hàng."));
        if (!"CUSTOMER".equals(customer.getRole().getName())
                || customer.getEffectiveAccountStatus() != AccountStatus.APPROVED
                || reason.isBlank() || reason.length() > 450) {
            throw new BusinessException("Đề xuất không hợp lệ. Lý do phải có từ 1 đến 450 ký tự.");
        }
        customerCare.addNote(id, staff, "Đề xuất tạm khóa tài khoản · " + reason);
    }

    @Transactional
    public void setBanned(User admin, Long id, boolean banned, String reason) {
        if (!admin.isAdmin()) throw new ForbiddenException("Chỉ Admin được cấm tài khoản.");
        if (reason.isBlank() || reason.length() > 450) {
            throw new BusinessException("Lý do phải có từ 1 đến 450 ký tự.");
        }
        User target = users.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy tài khoản."));
        AccountStatus expected = banned ? AccountStatus.APPROVED : AccountStatus.BANNED;
        if (target.isAdmin() || target.getEffectiveAccountStatus() != expected) {
            throw new BusinessException("Trạng thái tài khoản hiện tại không cho phép thao tác này.");
        }
        target.setAccountStatus(banned ? AccountStatus.BANNED : AccountStatus.APPROVED);
        audit.record(admin, banned ? "BAN_ACCOUNT" : "UNBAN_ACCOUNT", "USER", id, reason);
    }
}
