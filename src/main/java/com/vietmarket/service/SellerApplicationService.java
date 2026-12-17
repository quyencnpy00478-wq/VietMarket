package com.vietmarket.service;

import com.vietmarket.dto.SellerApplicationForm;
import com.vietmarket.dto.SellerApplicationProductForm;
import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.*;
import com.vietmarket.util.FileStorageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SellerApplicationService {

    private final SellerApplicationRepository applicationRepository;
    private final SellerApplicationHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final AddressRepository addressRepository;
    private final FileStorageUtil fileStorageUtil;
    private final NotificationService notificationService;
    private final EmailService emailService;
    private final AdminAuditService adminAuditService;

    @Value("${vietmarket.upload-dir:uploads}")
    private String uploadDir;

    public record SubmitOutcome(SellerApplication application, boolean duplicatePending) {}

    @Transactional(readOnly = true)
    public Optional<SellerApplication> findLatestOfUser(Long userId) {
        Optional<SellerApplication> opt = applicationRepository.findFirstByUserIdOrderByCreatedAtDesc(userId);
        opt.ifPresent(this::initializeDetails);
        return opt;
    }

    @Transactional(readOnly = true)
    public SellerApplication getForOwnerOrAdmin(Long applicationId, User viewer) {
        SellerApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hồ sơ đăng ký người bán #" + applicationId));
        if (viewer == null || (!viewer.isAdmin() && !app.getUser().getId().equals(viewer.getId()))) {
            throw new ForbiddenException("Bạn không có quyền xem thông tin hồ sơ này");
        }
        initializeDetails(app);
        return app;
    }

    @Transactional(readOnly = true)
    public List<SellerApplicationHistory> getHistories(Long applicationId) {
        List<SellerApplicationHistory> list = historyRepository.findByApplicationIdOrderByCreatedAtDescIdDesc(applicationId);
        list.forEach(h -> {
            if (h.getActor() != null) {
                h.getActor().getFullName();
            }
        });
        return list;
    }

    @Transactional(readOnly = true)
    public Page<SellerApplication> adminSearch(String kw, SellerApplicationStatus status, Pageable pageable) {
        String normalizedKw = (kw == null || kw.isBlank()) ? null : kw.trim();
        return applicationRepository.searchAdmin(normalizedKw, status, pageable);
    }

    @Transactional(readOnly = true)
    public long countByStatus(SellerApplicationStatus status) {
        return applicationRepository.countByStatus(status);
    }

    @Transactional(readOnly = true)
    public SellerApplicationForm prepareFormForUser(User user) {
        SellerApplicationForm form = new SellerApplicationForm();
        Optional<SellerApplication> existingOpt = findLatestOfUser(user.getId());
        if (existingOpt.isPresent()) {
            SellerApplication app = existingOpt.get();
            form.setSellerFullName(app.getSellerFullName());
            form.setSellerEmail(app.getSellerEmail());
            form.setSellerPhone(app.getSellerPhone());
            form.setSellerAddress(app.getSellerAddress());
            form.setStoreName(app.getStoreName());
            form.setStoreDescription(app.getStoreDescription());
            form.setBusinessAddress(app.getBusinessAddress());
            List<SellerApplicationProductForm> pForms = new ArrayList<>();
            for (SellerApplicationProduct p : app.getProducts()) {
                SellerApplicationProductForm pf = new SellerApplicationProductForm();
                pf.setName(p.getName());
                pf.setCategoryId(p.getCategory() != null ? p.getCategory().getId() : null);
                pf.setDescription(p.getDescription());
                pf.setPrice(p.getPrice());
                pf.setQuantity(p.getQuantity());
                pf.setExistingImageUrl(p.getImageUrl());
                pForms.add(pf);
            }
            if (pForms.isEmpty()) {
                pForms.add(new SellerApplicationProductForm());
            }
            form.setProducts(pForms);
            return form;
        }

        // Điền sẵn thông tin từ tài khoản & địa chỉ mặc định nếu có
        form.setSellerFullName(user.getFullName());
        form.setSellerEmail(user.getEmail());
        form.setSellerPhone(user.getPhone());
        String defaultAddr = addressRepository.findFirstByUserIdAndDefaultAddressTrue(user.getId())
                .map(Address::fullAddress)
                .orElse(user.getProvince() != null ? user.getProvince() : "");
        form.setSellerAddress(defaultAddr);
        form.setBusinessAddress(defaultAddr);
        form.getProducts().add(new SellerApplicationProductForm());
        return form;
    }

    /**
     * Nộp hoặc chỉnh sửa gửi lại hồ sơ người bán.
     * Khóa bản ghi User để tránh race-condition khi bấm gửi nhiều lần cùng lúc.
     */
    @Transactional
    public SubmitOutcome submitOrResubmit(User sessionUser,
                                          SellerApplicationForm form,
                                          List<MultipartFile> productImages) throws IOException {
        User user = userRepository.findByIdForUpdate(sessionUser.getId())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản"));

        if (user.isSeller()) {
            throw new BusinessException("Tài khoản của bạn đã có quyền người bán hàng.");
        }
        if (user.getRole() == null || !"CUSTOMER".equals(user.getRole().getName())) {
            throw new ForbiddenException("Chỉ tài khoản khách hàng mới có thể đăng ký trở thành người bán.");
        }
        if (!user.isEnabled() || user.getEffectiveAccountStatus() != AccountStatus.APPROVED) {
            throw new ForbiddenException("Tài khoản của bạn chưa ở trạng thái hoạt động để đăng ký người bán.");
        }

        // Chống tạo nhiều hồ sơ PENDING cho cùng một tài khoản (xử lý bấm gửi lặp)
        Optional<SellerApplication> pendingOpt =
                applicationRepository.findFirstByUserIdAndStatusOrderByCreatedAtDesc(
                        user.getId(), SellerApplicationStatus.PENDING);
        if (pendingOpt.isPresent()) {
            SellerApplication pending = pendingOpt.get();
            initializeDetails(pending);
            return new SubmitOutcome(pending, true);
        }

        if (form.getProducts() == null || form.getProducts().isEmpty()) {
            throw new BusinessException("Vui lòng khai báo ít nhất 1 sản phẩm dự kiến bán.");
        }

        // Kiểm tra & lưu ảnh sản phẩm dự kiến bán
        List<String> resolvedImageUrls = new ArrayList<>();
        for (int i = 0; i < form.getProducts().size(); i++) {
            SellerApplicationProductForm pf = form.getProducts().get(i);
            MultipartFile file = (productImages != null && i < productImages.size()) ? productImages.get(i) : null;
            String imageUrl = null;
            if (file != null && !file.isEmpty()) {
                fileStorageUtil.validateImage(file);
                imageUrl = fileStorageUtil.store(file, "seller-applications", uploadDir);
                pf.setExistingImageUrl(imageUrl);
            } else if (pf.getExistingImageUrl() != null && !pf.getExistingImageUrl().isBlank()) {
                imageUrl = pf.getExistingImageUrl().trim();
            }
            if (imageUrl == null || imageUrl.isBlank()) {
                throw new BusinessException("Sản phẩm thứ " + (i + 1) + " chưa có ảnh minh họa hợp lệ.");
            }
            resolvedImageUrls.add(imageUrl);
        }

        Optional<SellerApplication> latestRejectedOpt =
                applicationRepository.findFirstByUserIdOrderByCreatedAtDesc(user.getId())
                        .filter(a -> a.getStatus() == SellerApplicationStatus.REJECTED);

        LocalDateTime now = LocalDateTime.now();
        boolean isResubmit = latestRejectedOpt.isPresent();
        SellerApplication app = latestRejectedOpt.orElseGet(SellerApplication::new);

        app.setUser(user);
        app.setSellerFullName(form.getSellerFullName().trim());
        app.setSellerEmail(form.getSellerEmail().trim());
        app.setSellerPhone(form.getSellerPhone().trim());
        app.setSellerAddress(form.getSellerAddress().trim());
        app.setStoreName(form.getStoreName().trim());
        app.setStoreDescription(form.getStoreDescription().trim());
        app.setBusinessAddress(form.getBusinessAddress().trim());
        app.setStatus(SellerApplicationStatus.PENDING);
        app.setRejectionReason(null);
        app.setReviewedAt(null);
        app.setReviewedBy(null);
        app.setLastSubmittedAt(now);
        app.setSubmittedCount(isResubmit ? (app.getSubmittedCount() == null ? 1 : app.getSubmittedCount()) + 1 : 1);

        app.getProducts().clear();
        for (int i = 0; i < form.getProducts().size(); i++) {
            final int rowNum = i + 1;
            SellerApplicationProductForm pf = form.getProducts().get(i);
            Category cat = categoryRepository.findById(pf.getCategoryId())
                    .orElseThrow(() -> new BusinessException("Danh mục của sản phẩm thứ " + rowNum + " không tồn tại."));
            SellerApplicationProduct prod = SellerApplicationProduct.builder()
                    .name(pf.getName().trim())
                    .category(cat)
                    .description(pf.getDescription().trim())
                    .price(pf.getPrice())
                    .quantity(pf.getQuantity())
                    .imageUrl(resolvedImageUrls.get(i))
                    .sortOrder(i)
                    .build();
            app.addProduct(prod);
        }

        SellerApplicationHistory history = SellerApplicationHistory.builder()
                .action(isResubmit ? "RESUBMITTED" : "SUBMITTED")
                .status(SellerApplicationStatus.PENDING)
                .note(isResubmit ? "Người nộp chỉnh sửa thông tin và gửi xét duyệt lại." : "Nộp hồ sơ đăng ký trở thành người bán.")
                .actor(user)
                .build();
        app.addHistory(history);

        SellerApplication saved = applicationRepository.saveAndFlush(app);
        initializeDetails(saved);

        // Thông báo cho các Admin đang hoạt động (tránh gửi trùng cho cùng 1 lần nộp hồ sơ)
        String dedupeKey = "seller-app:" + saved.getId() + ":submit:" + saved.getSubmittedCount();
        String notifTitle = isResubmit ? "Hồ sơ người bán được gửi lại" : "Hồ sơ người bán mới";
        String notifContent = user.getFullName() + " vừa gửi hồ sơ gian hàng \"" + saved.getStoreName() + "\".";
        String notifLink = "/admin/seller-applications/" + saved.getId();
        userRepository.findByRoleName("ADMIN").stream()
                .filter(admin -> admin.isEnabled() && admin.getEffectiveAccountStatus() == AccountStatus.APPROVED)
                .collect(java.util.stream.Collectors.toMap(User::getId, admin -> admin, (a, b) -> a))
                .values()
                .forEach(admin -> notificationService.pushOnce(
                        admin, notifTitle, notifContent, notifLink, dedupeKey));

        return new SubmitOutcome(saved, false);
    }

    /**
     * Admin phê duyệt hồ sơ: khóa bản ghi, kiểm tra trạng thái PENDING và cập nhật thông tin gian hàng.
     */
    @Transactional
    public SellerApplication approve(Long applicationId, User admin) {
        if (admin == null || !admin.isAdmin()) {
            throw new ForbiddenException("Chỉ quản trị viên mới có quyền duyệt hồ sơ");
        }
        SellerApplication app = applicationRepository.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hồ sơ #" + applicationId));

        if (app.getStatus() != SellerApplicationStatus.PENDING) {
            String byName = app.getReviewedBy() != null ? app.getReviewedBy().getFullName() : "quản trị viên khác";
            throw new BusinessException("Hồ sơ này đã được xử lý trước đó (" + app.getStatus().getLabel() + ") bởi " + byName + ".");
        }

        LocalDateTime now = LocalDateTime.now();
        app.setStatus(SellerApplicationStatus.APPROVED);
        app.setRejectionReason(null);
        app.setReviewedAt(now);
        app.setReviewedBy(admin);

        User applicant = app.getUser();
        if (!applicant.isEnabled() || applicant.getEffectiveAccountStatus() != AccountStatus.APPROVED) {
            throw new BusinessException("Tài khoản người nộp hồ sơ hiện không ở trạng thái hoạt động, không thể cấp quyền người bán.");
        }
        applicant.setSellingApproved(true);
        applicant.setStoreName(app.getStoreName());
        applicant.setBusinessAddress(app.getBusinessAddress());
        if (applicant.getBio() == null || applicant.getBio().isBlank()) {
            applicant.setBio(app.getStoreDescription());
        }
        userRepository.save(applicant);

        app.addHistory(SellerApplicationHistory.builder()
                .action("APPROVED")
                .status(SellerApplicationStatus.APPROVED)
                .note("Admin phê duyệt hồ sơ và cấp quyền người bán cho gian hàng \"" + app.getStoreName() + "\".")
                .actor(admin)
                .build());

        SellerApplication saved = applicationRepository.save(app);

        adminAuditService.record(
                admin,
                "APPROVE_SELLER_APPLICATION",
                "SELLER_APPLICATION",
                saved.getId(),
                "Phê duyệt hồ sơ #" + saved.getId() + " cho " + applicant.getEmail() + " (" + saved.getStoreName() + ")"
        );

        notificationService.push(
                applicant,
                "Hồ sơ người bán đã được duyệt",
                "Chúc mừng! Gian hàng \"" + saved.getStoreName() + "\" đã được phê duyệt. Bạn đã có thể mở Kênh người bán và đăng sản phẩm.",
                "/seller"
        );
        sendDecisionEmailSafely(applicant, saved, true, null);
        return saved;
    }

    /**
     * Admin từ chối hồ sơ kèm lý do bắt buộc.
     */
    @Transactional
    public SellerApplication reject(Long applicationId, User admin, String reason) {
        if (admin == null || !admin.isAdmin()) {
            throw new ForbiddenException("Chỉ quản trị viên mới có quyền từ chối hồ sơ");
        }
        String cleanReason = reason == null ? "" : reason.trim();
        if (cleanReason.length() < 5) {
            throw new BusinessException("Vui lòng nhập lý do từ chối cụ thể (tối thiểu 5 ký tự).");
        }
        if (cleanReason.length() > 1000) {
            throw new BusinessException("Lý do từ chối không được vượt quá 1000 ký tự.");
        }

        SellerApplication app = applicationRepository.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hồ sơ #" + applicationId));

        if (app.getStatus() != SellerApplicationStatus.PENDING) {
            String byName = app.getReviewedBy() != null ? app.getReviewedBy().getFullName() : "quản trị viên khác";
            throw new BusinessException("Hồ sơ này đã được xử lý trước đó (" + app.getStatus().getLabel() + ") bởi " + byName + ".");
        }

        LocalDateTime now = LocalDateTime.now();
        app.setStatus(SellerApplicationStatus.REJECTED);
        app.setRejectionReason(cleanReason);
        app.setReviewedAt(now);
        app.setReviewedBy(admin);

        app.addHistory(SellerApplicationHistory.builder()
                .action("REJECTED")
                .status(SellerApplicationStatus.REJECTED)
                .note(cleanReason)
                .actor(admin)
                .build());

        SellerApplication saved = applicationRepository.save(app);

        adminAuditService.record(
                admin,
                "REJECT_SELLER_APPLICATION",
                "SELLER_APPLICATION",
                saved.getId(),
                "Từ chối hồ sơ #" + saved.getId() + " (" + saved.getUser().getEmail() + "): " + cleanReason
        );

        notificationService.push(
                saved.getUser(),
                "Hồ sơ người bán chưa được duyệt",
                "Hồ sơ gian hàng \"" + saved.getStoreName() + "\" bị từ chối với lý do: " + cleanReason + ". Bạn có thể chỉnh sửa và gửi lại.",
                "/seller-register"
        );
        sendDecisionEmailSafely(saved.getUser(), saved, false, cleanReason);
        return saved;
    }

    private void sendDecisionEmailSafely(User applicant, SellerApplication app, boolean approved, String reason) {
        try {
            emailService.sendSellerApplicationDecision(applicant, app.getStoreName(), approved, reason);
        } catch (Exception ignored) {
            // Email không chặn quy trình xét duyệt
        }
    }

    private void initializeDetails(SellerApplication app) {
        if (app.getUser() != null) {
            app.getUser().getFullName();
        }
        if (app.getReviewedBy() != null) {
            app.getReviewedBy().getFullName();
        }
        app.getProducts().forEach(p -> {
            if (p.getCategory() != null) {
                p.getCategory().getName();
            }
        });
        app.getHistories().forEach(h -> {
            if (h.getActor() != null) {
                h.getActor().getFullName();
            }
        });
    }
}
