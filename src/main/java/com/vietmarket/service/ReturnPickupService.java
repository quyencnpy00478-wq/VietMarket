package com.vietmarket.service;

import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.ReturnRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReturnPickupService {
    private static final ZoneId PICKUP_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ReturnRequestRepository returns;
    private final NotificationService notifications;
    private final ReturnRefundService refunds;

    public List<ReturnRequest> forOrder(Long orderId) {
        return returns.findByOrderIdOrderByCreatedAtDesc(orderId);
    }

    public LocalDate today() { return LocalDate.now(PICKUP_ZONE); }

    @Transactional
    public void book(Long orderId, Long returnId, User actor, LocalDate date, PickupWindow window,
                     String name, String phone) {
        ReturnRequest r = lock(returnId);
        requireOrderParticipant(r, orderId, actor, true);
        if (r.getPickupStatus() != PickupStatus.WAITING_BOOKING && r.getPickupStatus() != PickupStatus.BOOKED) {
            throw new BusinessException("Chỉ chọn hoặc sửa lịch trước khi CSKH xác nhận.");
        }
        LocalDate first = today();
        if (date == null || date.isBefore(first) || date.isAfter(first.plusDays(14)) || window == null) {
            throw new BusinessException("Chọn ngày lấy hàng trong 14 ngày tới và một khung giờ.");
        }
        String contact = requiredText(name, 2, 120, "Tên người giao hàng");
        String number = requiredText(phone, 9, 16, "Số điện thoại");
        if (!number.matches("(0[0-9]{9,10}|\\+84[0-9]{9,10})")) {
            throw new BusinessException("Số điện thoại liên hệ không hợp lệ.");
        }
        String location = r.getOrder().getShippingAddress();
        r.setPickupDate(date);
        r.setPickupWindow(window);
        r.setPickupName(contact);
        r.setPickupPhone(number);
        r.setPickupAddress(location);
        r.setPickupBookedAt(now());
        r.setPickupIssue(null);
        r.setPickupStatus(PickupStatus.BOOKED);
        notifications.push(r.getSeller(), "Đã yêu cầu shipper lấy hàng " + r.getCode(),
                "Người mua đã chọn lịch lấy hàng trả.", orderLink(r));
    }

    @Transactional
    public void schedule(Long id, User staff) {
        requireStaff(staff);
        ReturnRequest r = lock(id);
        requireStatus(r, PickupStatus.BOOKED);
        if (r.getPickupDate().isBefore(today())) {
            throw new BusinessException("Lịch đã qua. Hãy báo không lấy được hàng để khách chọn lại lịch.");
        }
        r.setPickupPin(Integer.toString(100000 + RANDOM.nextInt(900000)));
        r.setPickupScheduledAt(now());
        r.setPickupStatus(PickupStatus.SCHEDULED);
        notifications.push(r.getCustomer(), "Đã hẹn lấy hàng trả " + r.getCode(),
                "Mở chi tiết đơn hàng để xem lịch và mã bàn giao mô phỏng.", orderLink(r));
    }

    @Transactional
    public void confirmHandover(Long orderId, Long returnId, User buyer) {
        ReturnRequest r = lock(returnId);
        requireOrderParticipant(r, orderId, buyer, true);
        requireStatus(r, PickupStatus.SCHEDULED);
        if (r.getBuyerHandedOverAt() == null) {
            r.setBuyerHandedOverAt(now());
        }
    }

    @Transactional
    public void collect(Long id, User staff, String pin) {
        requireStaff(staff);
        ReturnRequest r = lock(id);
        requireStatus(r, PickupStatus.SCHEDULED);
        if (r.isSellerReviewRequired() && r.getBuyerHandedOverAt() == null) {
            throw new BusinessException("Chờ người mua xác nhận đã bàn giao kiện hàng.");
        }
        if (!r.getPickupPin().equals(pin == null ? "" : pin.strip())) {
            throw new BusinessException("Mã bàn giao không đúng. Chưa xác nhận lấy hàng.");
        }
        r.setPickupPin(null);
        r.setPickupCollectedAt(now());
        r.setPickupStatus(PickupStatus.COLLECTED);
        r.setStatus(ReturnStatus.RETURNING);
        notifications.push(r.getCustomer(), "Đã lấy hàng trả " + r.getCode(),
                "Hàng đang được chuyển về người bán trong luồng mô phỏng.", orderLink(r));
        notifications.push(r.getSeller(), "Có hàng trả đang chuyển về " + r.getCode(),
                "Khi nhận lại hàng, hãy mở đơn và xác nhận đã nhận hàng trả.", orderLink(r));
    }

    @Transactional
    public void fail(Long id, User staff, String reason) {
        requireStaff(staff);
        ReturnRequest r = lock(id);
        if (r.getPickupStatus() != PickupStatus.SCHEDULED && r.getPickupStatus() != PickupStatus.BOOKED) {
            throw new BusinessException("Chỉ yêu cầu có lịch mới được báo lấy hàng không thành công.");
        }
        r.setPickupIssue(requiredText(reason, 3, 450, "Lý do"));
        r.setPickupPin(null);
        r.setPickupScheduledAt(null);
        r.setBuyerHandedOverAt(null);
        r.setPickupStatus(PickupStatus.WAITING_BOOKING);
        notifications.push(r.getCustomer(), "Vui lòng đặt lại lịch lấy hàng " + r.getCode(),
                r.getPickupIssue(), orderLink(r));
    }

    @Transactional
    public void receive(Long orderId, Long returnId, User actor) {
        ReturnRequest r = lock(returnId);
        requireOrderParticipant(r, orderId, actor, false);
        requireStatus(r, PickupStatus.COLLECTED);
        r.setPickupReceivedAt(now());
        r.setPickupStatus(PickupStatus.RECEIVED);
        if (r.isSellerReviewRequired() && r.getRefundAmount() != null && r.getRefundAmount().signum() > 0) {
            refunds.recordApprovedRefund(r, actor);
        } else if (r.getRefundStatus() == RefundStatus.NONE || r.getRefundStatus() == RefundStatus.REJECTED) {
            r.setStatus(ReturnStatus.COMPLETED);
        }
        notifications.push(r.getCustomer(), "Người bán đã nhận hàng trả " + r.getCode(),
                "Bạn có thể theo dõi tiến trình đổi trả trong chi tiết đơn hàng.", orderLink(r));
    }

    private ReturnRequest lock(Long id) {
        return returns.findForUpdate(id).orElseThrow(() -> new NotFoundException("Không tìm thấy yêu cầu đổi trả."));
    }

    private static void requireOrderParticipant(ReturnRequest r, Long orderId, User actor, boolean buyer) {
        User owner = buyer ? r.getCustomer() : r.getSeller();
        if (!r.getOrder().getId().equals(orderId) || !owner.getId().equals(actor.getId())) {
            throw new ForbiddenException("Bạn không có quyền thực hiện bước lấy hàng này.");
        }
    }

    private static void requireStaff(User actor) {
        if (!actor.isCustomerService() || actor.isAdmin()) {
            throw new ForbiddenException("Chỉ nhân viên CSKH được điều phối lấy hàng.");
        }
    }

    private static void requireStatus(ReturnRequest r, PickupStatus status) {
        if (r.getPickupStatus() != status) {
            throw new BusinessException("Không thể thực hiện bước này ở trạng thái hiện tại.");
        }
    }

    private static String requiredText(String value, int min, int max, String label) {
        String clean = value == null ? "" : value.strip();
        if (clean.length() < min || clean.length() > max) {
            throw new BusinessException(label + " phải có từ " + min + " đến " + max + " ký tự.");
        }
        return clean;
    }

    private static LocalDateTime now() { return LocalDateTime.now(PICKUP_ZONE); }

    private static String orderLink(ReturnRequest r) { return "/orders/" + r.getOrder().getId() + "#doi-tra"; }
}
