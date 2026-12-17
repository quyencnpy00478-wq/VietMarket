package com.vietmarket.service;

import com.vietmarket.dto.ReviewForm;
import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Nghiệp vụ đánh giá người bán.
 * QUY TẮC: chỉ được đánh giá khi đơn hàng đã ở trạng thái COMPLETED,
 * và mỗi đơn chỉ đánh giá một lần.
 */
@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final NotificationService notificationService;

    @Transactional
    public Review create(ReviewForm form, User reviewer) {
        Order order = orderRepository.findById(form.getOrderId())
                .orElseThrow(() -> new BusinessException("Đơn hàng không tồn tại"));

        if (!order.getBuyer().getId().equals(reviewer.getId())) {
            throw new ForbiddenException("Chỉ người mua mới được đánh giá đơn hàng này");
        }
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new BusinessException("Chỉ được đánh giá khi đơn hàng đã hoàn tất");
        }
        if (reviewRepository.existsByReviewerIdAndOrderId(reviewer.getId(), order.getId())) {
            throw new BusinessException("Bạn đã đánh giá đơn hàng này rồi");
        }
        if (form.getRating() == null || form.getRating() < 1 || form.getRating() > 5) {
            throw new BusinessException("Số sao phải từ 1 đến 5");
        }

        Review r = new Review();
        r.setReviewer(reviewer);
        r.setSeller(order.getSeller());
        r.setOrder(order);
        r.setProduct(order.getDetails().isEmpty() ? null : order.getDetails().get(0).getProduct());
        r.setRating(form.getRating());
        r.setComment(form.getComment() == null ? null : form.getComment().trim());

        Review saved = reviewRepository.save(r);

        notificationService.push(order.getSeller(),
                "Bạn nhận được đánh giá mới",
                reviewer.getFullName() + " đánh giá " + form.getRating() + " sao",
                "/seller/reviews");

        return saved;
    }

    public List<Review> ofSeller(Long sellerId) {
        return reviewRepository.findBySellerIdOrderByCreatedAtDesc(sellerId);
    }

    public List<Review> ofProduct(Long productId) {
        return reviewRepository.findByProductIdOrderByCreatedAtDesc(productId);
    }

    /** Điểm uy tín người bán (0-5), làm tròn 1 chữ số thập phân. */
    public double reputationOf(Long sellerId) {
        Double avg = reviewRepository.avgRatingOfSeller(sellerId);
        return avg == null ? 0 : Math.round(avg * 10) / 10.0;
    }

    public long countOf(Long sellerId) {
        return reviewRepository.countBySellerId(sellerId);
    }

    public boolean canReview(Long orderId, Long reviewerId) {
        return orderRepository.findById(orderId)
                .map(o -> o.getStatus() == OrderStatus.COMPLETED
                        && o.getBuyer().getId().equals(reviewerId)
                        && !reviewRepository.existsByReviewerIdAndOrderId(reviewerId, orderId))
                .orElse(false);
    }

    /** Danh sách đánh giá do một người dùng viết. */
    public List<Review> ofReviewer(Long reviewerId) {
        return reviewRepository.findByReviewerIdOrderByCreatedAtDesc(reviewerId);
    }

    /**
     * Tìm id đơn hàng mà người dùng đã mua sản phẩm này, đơn đã hoàn tất
     * và chưa được đánh giá. Trả về null nếu không có.
     * Dùng để hiện nút "Viết đánh giá" ở trang chi tiết sản phẩm.
     */
    public Long findReviewableOrderId(Long buyerId, Long productId) {
        return orderRepository.findByBuyerIdOrderByCreatedAtDesc(buyerId).stream()
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED)
                .filter(o -> o.getDetails().stream()
                        .anyMatch(d -> d.getProduct() != null && d.getProduct().getId().equals(productId)))
                .filter(o -> !reviewRepository.existsByReviewerIdAndOrderId(buyerId, o.getId()))
                .map(Order::getId)
                .findFirst()
                .orElse(null);
    }

    /** Xóa đánh giá - chỉ người viết hoặc ADMIN mới được xóa. */
    public void delete(Long reviewId, User requester) {
        Review r = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new BusinessException("Đánh giá không tồn tại"));
        if (!r.getReviewer().getId().equals(requester.getId()) && !requester.isAdmin()) {
            throw new ForbiddenException("Bạn không có quyền xóa đánh giá này");
        }
        reviewRepository.delete(r);
    }
}
