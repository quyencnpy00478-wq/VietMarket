package com.vietmarket.service;

import com.vietmarket.dto.ReturnForm;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Nghiệp vụ đổi/trả hàng và hoàn tiền.
 *
 * Người bán xác nhận yêu cầu mới. CSKH điều phối lấy hàng trả.
 * Người bán trả tiền cho người mua sau khi nhận lại hàng.
 */
@Service
@RequiredArgsConstructor
public class ReturnRefundService {

    /** Đổi trả chỉ được gửi trong vòng 7 ngày kể từ khi đơn hoàn tất. */
    public static final int RETURN_WINDOW_DAYS = 7;

    private final ReturnRequestRepository returnRepository;
    private final RefundRequestRepository refundRepository;
    private final OrderRepository orderRepository;
    private final NotificationService notificationService;

    // ==================== ĐỔI TRẢ ====================

    /** Tạo yêu cầu đổi trả cho một đơn hàng (CSKH tạo hộ khách). */
    @Transactional
    public ReturnRequest createReturn(ReturnForm form, User actor) {
        if (!actor.isCustomerService() || actor.isAdmin()) {
            throw new ForbiddenException("Chỉ nhân viên CSKH được tạo hộ yêu cầu đổi trả.");
        }
        String code = form.getOrderCode() == null ? "" : form.getOrderCode().strip();
        Long id = orderRepository.findByCode(code)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn hàng có mã " + code)).getId();
        return create(form, lockOrder(id));
    }

    @Transactional
    public ReturnRequest requestRefund(Long orderId, String reason, String description, User buyer) {
        Order order = lockOrder(orderId);
        if (!order.getBuyer().getId().equals(buyer.getId())) {
            throw new ForbiddenException("Chỉ người mua của đơn mới được yêu cầu hoàn tiền.");
        }
        ReturnForm form = new ReturnForm();
        form.setReason(reason);
        form.setDescription(description);
        form.setQuantity(order.getTotalQuantity());
        form.setRefundAmount(order.getGrandTotal());
        return create(form, order);
    }

    public boolean isWithinReturnWindow(Order order) {
        return (order.getStatus() == OrderStatus.DELIVERED || order.getStatus() == OrderStatus.COMPLETED)
                && (order.getReturnWindowStart() == null || !order.getReturnWindowStart().isBefore(
                        LocalDateTime.now().minusDays(RETURN_WINDOW_DAYS)));
    }

    private ReturnRequest create(ReturnForm form, Order order) {
        if (!isWithinReturnWindow(order)) {
            throw new BusinessException("Chỉ đơn đã giao hoặc hoàn tất trong vòng 7 ngày mới được yêu cầu đổi trả.");
        }
        requireEvidence(order);

        List<ReturnRequest> existing = returnRepository.findByOrderId(order.getId());
        if (existing.stream().anyMatch(r -> r.getStatus().isOpen() || r.getRefundStatus() == RefundStatus.PAID)) {
            throw new BusinessException("Đơn đã có yêu cầu đang xử lý hoặc đã được hoàn tiền.");
        }

        String reason = form.getReason() == null ? "" : form.getReason().strip();
        if (reason.length() < 5 || reason.length() > 200) {
            throw new BusinessException("Lý do phải từ 5 đến 200 ký tự.");
        }
        String description = form.getDescription() == null ? "" : form.getDescription().strip();
        if (description.length() > 4000) {
            throw new BusinessException("Mô tả tối đa 4000 ký tự.");
        }

        int qty = form.getQuantity() == null ? 1 : form.getQuantity();
        if (qty < 1) {
            throw new BusinessException("Số lượng đổi trả phải ít nhất là 1");
        }
        if (qty > order.getTotalQuantity()) {
            throw new BusinessException("Số lượng đổi trả không được vượt quá số lượng trong đơn ("
                    + order.getTotalQuantity() + ")");
        }

        // Số tiền hoàn đề nghị không được vượt quá giá trị đơn hàng
        BigDecimal refundAmount = form.getRefundAmount();
        if (refundAmount != null) {
            if (refundAmount.compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("Số tiền hoàn không được âm");
            }
            if (refundAmount.compareTo(order.getGrandTotal()) > 0) {
                throw new BusinessException("Số tiền hoàn đề nghị (" + refundAmount
                        + " đ) không được vượt quá tổng giá trị đơn hàng (" + order.getGrandTotal() + " đ)");
            }
        }

        ReturnRequest r = new ReturnRequest();
        r.setCode(generateCode("RT"));
        r.setOrder(order);
        r.setCustomer(order.getBuyer());
        r.setSeller(order.getSeller());
        r.setReason(reason);
        r.setDescription(description.isEmpty() ? null : description);
        r.setSellerReviewRequired(true);
        r.setQuantity(qty);
        r.setRefundAmount(refundAmount);
        r.setStatus(ReturnStatus.PENDING);
        r.setRefundStatus(RefundStatus.NONE);
        if (order.getDetails() != null && order.getDetails().size() == 1) {
            r.setOrderDetail(order.getDetails().get(0));
        }
        ReturnRequest saved = returnRepository.save(r);

        notificationService.push(order.getSeller(), "Yêu cầu đổi trả " + saved.getCode(),
                "Đơn " + order.getCode() + ": " + r.getReason(), "/orders/" + order.getId() + "#doi-tra");
        notificationService.push(order.getBuyer(), "Yêu cầu đổi trả " + saved.getCode() + " đã được tạo",
                r.getReason(), "/orders/" + order.getId() + "#doi-tra");
        return saved;
    }

    @Transactional
    public void reviewBySeller(Long orderId, Long id, boolean approve, String note, User seller) {
        ReturnRequest request = lockReturn(id);
        requireSeller(request, orderId, seller);
        if (!request.isAwaitingSellerReview()) {
            throw new BusinessException("Yêu cầu này không còn chờ người bán xác nhận.");
        }

        String decision = note == null ? "" : note.strip();
        if (decision.length() > 1000 || (!approve && decision.isEmpty())) {
            throw new BusinessException("Lý do từ chối là bắt buộc và ghi chú tối đa 1000 ký tự.");
        }
        if (approve) {
            requireEvidence(request.getOrder());
            request.setSellerReviewRequired(true);
            request.setStatus(ReturnStatus.APPROVED);
            request.setPickupStatus(PickupStatus.WAITING_BOOKING);
        } else {
            request.setStatus(ReturnStatus.REJECTED);
            request.setRefundStatus(RefundStatus.REJECTED);
        }
        request.setDecisionNote(decision.isEmpty() ? null : decision);
        request.setDecidedBy(seller);
        request.setDecidedAt(LocalDateTime.now());
        notificationService.push(request.getCustomer(), "Cập nhật yêu cầu " + request.getCode(),
                approve ? "Người bán đã xác nhận. Hãy chọn lịch shipper tới lấy hàng." : decision,
                "/orders/" + orderId + "#doi-tra");
    }

    private void requireEvidence(Order order) {
        if (order.getPackingVideo() == null || order.getUnboxingVideo() == null) {
            throw new BusinessException("Yêu cầu hoàn tiền cần cả video đóng gói của người bán và video mở kiện của người mua.");
        }
    }

    private Order lockOrder(Long orderId) {
        return orderRepository.findForStatusUpdate(orderId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng."));
    }

    public ReturnRequest findReturn(Long id) {
        return returnRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy yêu cầu đổi trả"));
    }

    public Page<ReturnRequest> searchReturns(String kw, ReturnStatus status, Pageable pageable) {
        return returnRepository.search(kw == null || kw.isBlank() ? null : kw.trim(), status, pageable);
    }

    public List<ReturnRequest> recentReturns() {
        return returnRepository.findTop10ByOrderByCreatedAtDesc();
    }

    public long countReturns(ReturnStatus s) {
        return returnRepository.countByStatus(s);
    }

    /** Lập khoản hoàn khi người bán nhận lại hàng trong quy trình hiện tại. */
    void recordApprovedRefund(ReturnRequest request, User seller) {
        RefundRequest refund = new RefundRequest();
        refund.setCode(generateCode("RF"));
        refund.setReturnRequest(request);
        refund.setOrder(request.getOrder());
        refund.setCustomer(request.getCustomer());
        refund.setAmount(request.getRefundAmount());
        refund.setReason("Hoàn tiền theo yêu cầu đổi trả " + request.getCode());
        refund.setStatus(RefundStatus.APPROVED);
        refund.setRequestedBy(request.getCustomer());
        refund.setApprovedBy(seller);
        refund.setApprovedAt(LocalDateTime.now());
        refundRepository.save(refund);
        request.setRefundStatus(RefundStatus.APPROVED);
    }

    public List<RefundRequest> refundsForReturn(Long returnId) {
        return refundRepository.findByReturnRequestId(returnId);
    }

    public Page<RefundRequest> searchRefunds(String kw, RefundStatus status, Pageable pageable) {
        return refundRepository.search(kw == null || kw.isBlank() ? null : kw.trim(), status, pageable);
    }

    public List<RefundRequest> recentRefunds() {
        return refundRepository.findTop10ByOrderByCreatedAtDesc();
    }

    public long countRefunds(RefundStatus s) {
        return refundRepository.countByStatus(s);
    }

    @Transactional
    public void confirmPaidBySeller(Long orderId, Long returnId, User seller) {
        ReturnRequest request = lockReturn(returnId);
        requireSeller(request, orderId, seller);
        if (!request.isSellerRefundPayable()) {
            throw new BusinessException("Chỉ xác nhận hoàn tiền khi yêu cầu đã được chấp nhận và đủ điều kiện trả tiền.");
        }

        List<RefundRequest> active = refundsForReturn(returnId).stream()
                .filter(r -> r.getStatus() == RefundStatus.PENDING || r.getStatus() == RefundStatus.APPROVED)
                .toList();
        if (active.size() != 1) {
            throw new BusinessException("Không xác định được khoản hoàn cần ghi nhận.");
        }
        RefundRequest refund = active.getFirst();
        LocalDateTime paidAt = LocalDateTime.now();
        if (refund.getStatus() == RefundStatus.PENDING) {
            refund.setApprovedBy(seller);
            refund.setApprovedAt(paidAt);
        }
        refund.setStatus(RefundStatus.PAID);
        refund.setPaidAt(paidAt);
        request.setRefundStatus(RefundStatus.PAID);
        request.setStatus(ReturnStatus.COMPLETED);
        notificationService.push(request.getCustomer(), "Người bán đã hoàn tiền đơn " + request.getOrder().getCode(),
                "Người bán đã xác nhận trả lại " + refund.getAmount() + " đ.",
                "/orders/" + orderId + "#doi-tra");
    }

    private void requireSeller(ReturnRequest request, Long orderId, User actor) {
        if (!request.getOrder().getId().equals(orderId) || !request.getSeller().getId().equals(actor.getId())) {
            throw new ForbiddenException("Chỉ người bán của đơn mới được duyệt trả hàng và xác nhận hoàn tiền.");
        }
    }

    private ReturnRequest lockReturn(Long id) {
        return returnRepository.findForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy yêu cầu đổi trả"));
    }

    private String generateCode(String prefix) {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String rand = UUID.randomUUID().toString().replace("-", "").substring(0, 4).toUpperCase(Locale.ROOT);
        return prefix + date + rand;
    }
}
