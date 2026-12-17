package com.vietmarket.service;

import com.vietmarket.dto.ExchangeForm;
import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

/**
 * Nghiệp vụ TRAO ĐỔI HÀNG HÓA - chức năng quan trọng nhất của VIETMARKET.
 *
 * Luồng trạng thái:
 *   PENDING (chờ phản hồi)
 *     -> NEGOTIATING (đang thương lượng)
 *     -> ACCEPTED (chấp nhận) -> SHIPPING (đang giao) -> COMPLETED (hoàn tất)
 *     -> REJECTED (từ chối)
 *     -> CANCELLED (một bên hủy)
 */
@Service
@RequiredArgsConstructor
public class ExchangeService {

    private final ExchangeRequestRepository exchangeRepository;
    private final ProductRepository productRepository;
    private final NotificationService notificationService;

    /** Gửi đề nghị trao đổi. */
    @Transactional
    public ExchangeRequest create(ExchangeForm form, User requester) {
        Product target = productRepository.findById(form.getTargetProductId())
                .orElseThrow(() -> new BusinessException("Sản phẩm muốn trao đổi không tồn tại"));

        if (target.getSeller().getId().equals(requester.getId())) {
            throw new BusinessException("Bạn không thể gửi đề nghị trao đổi cho sản phẩm của chính mình");
        }
        if (target.getTradeType() == TradeType.SALE) {
            throw new BusinessException("Sản phẩm này chỉ bán, không nhận trao đổi");
        }
        if (!target.isAvailable()) {
            throw new BusinessException("Sản phẩm này hiện không còn để trao đổi");
        }

        Product offered = productRepository.findById(form.getOfferedProductId())
                .orElseThrow(() -> new BusinessException("Sản phẩm bạn đem đổi không tồn tại"));

        if (!offered.getSeller().getId().equals(requester.getId())) {
            throw new ForbiddenException("Bạn chỉ có thể đem sản phẩm của chính mình ra trao đổi");
        }
        if (!offered.isAvailable()) {
            throw new BusinessException("Sản phẩm \"" + offered.getName() + "\" của bạn hiện không còn hàng");
        }
        if (offered.getId().equals(target.getId())) {
            throw new BusinessException("Không thể trao đổi một sản phẩm với chính nó");
        }

        // Chống spam: mỗi cặp (người gửi, sản phẩm đích) chỉ 1 yêu cầu đang mở
        if (exchangeRepository.countActiveRequest(requester.getId(), target.getId()) > 0) {
            throw new BusinessException("Bạn đã có một yêu cầu trao đổi đang xử lý cho sản phẩm này");
        }

        ExchangeRequest req = new ExchangeRequest();
        req.setCode(generateCode());
        req.setRequester(requester);
        req.setOwner(target.getSeller());
        req.setTargetProduct(target);
        req.setOfferedProduct(offered);
        req.setCashDifference(form.getCashDifference() == null ? BigDecimal.ZERO : form.getCashDifference());
        req.setMessage(form.getMessage());
        req.setStatus(ExchangeStatus.PENDING);

        // Lưu chi tiết hai bên
        req.getItems().add(new ExchangeItem(req, offered, "OFFERED", "Sản phẩm đem đổi"));
        req.getItems().add(new ExchangeItem(req, target, "TARGET", "Sản phẩm muốn lấy"));

        ExchangeRequest saved = exchangeRepository.save(req);

        notificationService.push(target.getSeller(),
                "Có đề nghị trao đổi mới",
                requester.getFullName() + " muốn đổi \"" + offered.getName() + "\" lấy \"" + target.getName() + "\"",
                "/exchange/" + saved.getId());

        return saved;
    }

    public ExchangeRequest findById(Long id) {
        return exchangeRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Yêu cầu trao đổi không tồn tại"));
    }

    /** Chỉ hai bên (hoặc admin) mới xem được chi tiết. */
    public ExchangeRequest findForUser(Long id, User user) {
        ExchangeRequest r = findById(id);
        if (!r.involves(user.getId()) && !user.isAdmin()) {
            throw new ForbiddenException("Bạn không có quyền xem yêu cầu trao đổi này");
        }
        return r;
    }

    public List<ExchangeRequest> ofUser(Long userId) {
        return exchangeRepository.findAllInvolving(userId);
    }

    public List<ExchangeRequest> inboxOf(Long ownerId) {
        return exchangeRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId);
    }

    public List<ExchangeRequest> sentBy(Long requesterId) {
        return exchangeRepository.findByRequesterIdOrderByCreatedAtDesc(requesterId);
    }

    /**
     * Chủ sản phẩm chấp nhận / từ chối.
     * Khi chấp nhận: đánh dấu cả hai sản phẩm là "đang trao đổi" để không ai mua nữa.
     */
    @Transactional
    public void respond(Long id, boolean accept, User actor) {
        ExchangeRequest r = findById(id);
        if (!r.getOwner().getId().equals(actor.getId())) {
            throw new ForbiddenException("Chỉ người đăng sản phẩm mới được phản hồi yêu cầu này");
        }
        if (r.getStatus() != ExchangeStatus.PENDING && r.getStatus() != ExchangeStatus.NEGOTIATING) {
            throw new BusinessException("Yêu cầu này đã được xử lý rồi");
        }

        if (accept) {
            Product target = r.getTargetProduct();
            Product offered = r.getOfferedProduct();
            if (target == null || offered == null || !target.isAvailable() || !offered.isAvailable()) {
                throw new BusinessException("Một trong hai sản phẩm hiện không còn có thể trao đổi.");
            }
            r.setStatus(ExchangeStatus.ACCEPTED);
            target.setStatus(ProductStatus.EXCHANGING);
            offered.setStatus(ProductStatus.EXCHANGING);
            productRepository.save(target);
            productRepository.save(offered);
        } else {
            r.setStatus(ExchangeStatus.REJECTED);
        }
        exchangeRepository.save(r);

        notificationService.push(r.getRequester(),
                accept ? "Đề nghị trao đổi được chấp nhận" : "Đề nghị trao đổi bị từ chối",
                "Mã giao dịch " + r.getCode(),
                "/exchange/" + r.getId());
    }

    /** Hai bên thương lượng: cập nhật ghi chú và chuyển sang NEGOTIATING. */
    @Transactional
    public void negotiate(Long id, String note, BigDecimal newCash, User actor) {
        ExchangeRequest r = findById(id);
        if (!r.involves(actor.getId())) {
            throw new ForbiddenException("Bạn không thuộc giao dịch này");
        }
        if (!r.getStatus().isActive()) {
            throw new BusinessException("Giao dịch đã kết thúc, không thể thương lượng");
        }
        if (note == null || note.isBlank()) {
            throw new BusinessException("Vui lòng nhập nội dung thương lượng");
        }
        r.setNegotiationNote(note.trim());
        if (newCash != null && newCash.compareTo(BigDecimal.ZERO) >= 0) {
            r.setCashDifference(newCash);
        }
        if (r.getStatus() == ExchangeStatus.PENDING) {
            r.setStatus(ExchangeStatus.NEGOTIATING);
        }
        exchangeRepository.save(r);

        User other = r.getRequester().getId().equals(actor.getId()) ? r.getOwner() : r.getRequester();
        notificationService.push(other,
                "Tin nhắn thương lượng mới",
                actor.getFullName() + ": " + note.trim(),
                "/exchange/" + r.getId());
    }

    /** Chuyển sang đang giao hàng (sau khi đã chấp nhận). */
    @Transactional
    public void ship(Long id, User actor) {
        ExchangeRequest r = findById(id);
        if (!r.involves(actor.getId())) {
            throw new ForbiddenException("Bạn không thuộc giao dịch này");
        }
        if (r.getStatus() != ExchangeStatus.ACCEPTED) {
            throw new BusinessException("Chỉ giao dịch đã chấp nhận mới được chuyển sang đang giao");
        }
        r.setStatus(ExchangeStatus.SHIPPING);
        exchangeRepository.save(r);

        User other = r.getRequester().getId().equals(actor.getId()) ? r.getOwner() : r.getRequester();
        notificationService.push(other, "Giao dịch đang giao hàng",
                "Mã " + r.getCode() + " đã được gửi đi", "/exchange/" + r.getId());
    }

    /**
     * Hoàn tất giao dịch: đánh dấu hai sản phẩm đã bán/đã trao đổi.
     * Sau bước này hai bên mới được đánh giá nhau.
     */
    @Transactional
    public void complete(Long id, User actor) {
        ExchangeRequest r = findById(id);
        if (!r.involves(actor.getId())) {
            throw new ForbiddenException("Bạn không thuộc giao dịch này");
        }
        if (r.getStatus() != ExchangeStatus.SHIPPING && r.getStatus() != ExchangeStatus.ACCEPTED) {
            throw new BusinessException("Chỉ giao dịch đang giao hoặc đã chấp nhận mới được hoàn tất");
        }
        r.setStatus(ExchangeStatus.COMPLETED);

        if (r.getTargetProduct() != null && r.getTargetProduct().getStatus() == ProductStatus.EXCHANGING) {
            r.getTargetProduct().setStatus(ProductStatus.SOLD);
            productRepository.save(r.getTargetProduct());
        }
        if (r.getOfferedProduct() != null && r.getOfferedProduct().getStatus() == ProductStatus.EXCHANGING) {
            r.getOfferedProduct().setStatus(ProductStatus.SOLD);
            productRepository.save(r.getOfferedProduct());
        }
        exchangeRepository.save(r);

        User other = r.getRequester().getId().equals(actor.getId()) ? r.getOwner() : r.getRequester();
        notificationService.push(other, "Giao dịch trao đổi hoàn tất",
                "Mã " + r.getCode() + " đã hoàn tất. Bạn có thể đánh giá đối phương.",
                "/exchange/" + r.getId());
    }

    /** Hủy giao dịch: người liên quan hoặc Admin có quyền hủy và mở khóa sản phẩm về lại còn hàng. */
    @Transactional
    public void cancel(Long id, User actor) {
        ExchangeRequest r = findById(id);
        if (!r.involves(actor.getId()) && !actor.isAdmin()) {
            throw new ForbiddenException("Bạn không thuộc giao dịch này");
        }
        if (!r.getStatus().isActive()) {
            throw new BusinessException("Giao dịch đã kết thúc, không thể hủy");
        }
        r.setStatus(ExchangeStatus.CANCELLED);

        if (r.getTargetProduct() != null && r.getTargetProduct().getStatus() == ProductStatus.EXCHANGING) {
            r.getTargetProduct().setStatus(ProductStatus.AVAILABLE);
            productRepository.save(r.getTargetProduct());
        }
        if (r.getOfferedProduct() != null && r.getOfferedProduct().getStatus() == ProductStatus.EXCHANGING) {
            r.getOfferedProduct().setStatus(ProductStatus.AVAILABLE);
            productRepository.save(r.getOfferedProduct());
        }
        exchangeRepository.save(r);

        if (actor.isAdmin() && !r.involves(actor.getId())) {
            notificationService.push(r.getRequester(), "Giao dịch trao đổi bị hủy bởi Quản trị viên",
                    "Mã " + r.getCode(), "/exchange/" + r.getId());
            notificationService.push(r.getOwner(), "Giao dịch trao đổi bị hủy bởi Quản trị viên",
                    "Mã " + r.getCode(), "/exchange/" + r.getId());
        } else {
            User other = r.getRequester().getId().equals(actor.getId()) ? r.getOwner() : r.getRequester();
            notificationService.push(other, "Giao dịch trao đổi đã hủy",
                    "Mã " + r.getCode(), "/exchange/" + r.getId());
        }
    }

    public long countAll() {
        return exchangeRepository.count();
    }

    private String generateCode() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String rand = UUID.randomUUID().toString().replace("-", "").substring(0, 4).toUpperCase();
        return "EX" + date + rand;
    }
}
