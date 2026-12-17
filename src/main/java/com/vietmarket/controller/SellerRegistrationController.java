package com.vietmarket.controller;

import com.vietmarket.dto.SellerApplicationForm;
import com.vietmarket.dto.SellerApplicationProductForm;
import com.vietmarket.entity.SellerApplication;
import com.vietmarket.entity.SellerApplicationStatus;
import com.vietmarket.entity.User;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.CategoryService;
import com.vietmarket.service.MessageService;
import com.vietmarket.service.NotificationService;
import com.vietmarket.service.SellerApplicationService;
import com.vietmarket.util.FileStorageUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Luồng Đăng ký trở thành người bán cho tài khoản đã đăng nhập:
 * xem trạng thái, điền/chỉnh sửa hồ sơ 3 nhóm thông tin và gửi xét duyệt.
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class SellerRegistrationController {

    private final SellerApplicationService applicationService;
    private final CategoryService categoryService;
    private final MessageService messageService;
    private final NotificationService notificationService;
    private final FileStorageUtil fileStorageUtil;
    private final CurrentUser currentUser;

    @Value("${vietmarket.upload-dir:uploads}")
    private String uploadDir;

    @GetMapping({"/seller-register", "/account/seller-register"})
    public String view(@RequestParam(value = "edit", required = false) Boolean edit, Model model) {
        User me = currentUser.require();
        if (!me.isSeller() && (me.getRole() == null || !"CUSTOMER".equals(me.getRole().getName()))) {
            throw new ForbiddenException("Chỉ tài khoản khách hàng mới có thể đăng ký trở thành người bán.");
        }
        Optional<SellerApplication> latestOpt = applicationService.findLatestOfUser(me.getId());
        SellerApplication latest = latestOpt.orElse(null);

        if (!model.containsAttribute("sellerAppForm")) {
            model.addAttribute("sellerAppForm", applicationService.prepareFormForUser(me));
        }

        boolean showForm = !me.isSeller()
                && (latest == null || latest.getStatus() == SellerApplicationStatus.REJECTED);
        prepareViewModel(model, me, latest, showForm);
        return "user/seller-register";
    }

    @PostMapping({"/seller-register", "/account/seller-register"})
    public String submit(@Valid @ModelAttribute("sellerAppForm") SellerApplicationForm form,
                         BindingResult binding,
                         @RequestParam(value = "productImages", required = false) List<MultipartFile> productImages,
                         Model model,
                         RedirectAttributes ra) {
        User me = currentUser.require();
        if (!me.isSeller() && (me.getRole() == null || !"CUSTOMER".equals(me.getRole().getName()))) {
            throw new ForbiddenException("Chỉ tài khoản khách hàng mới có thể đăng ký trở thành người bán.");
        }
        Optional<SellerApplication> latestOpt = applicationService.findLatestOfUser(me.getId());
        SellerApplication latest = latestOpt.orElse(null);

        if (me.isSeller()) {
            ra.addFlashAttribute("infoMessage", "Tài khoản của bạn đã có quyền người bán.");
            return "redirect:/seller";
        }

        // Nếu đang có hồ sơ PENDING -> xử lý chống gửi trùng mà không tạo đơn thứ 2
        if (latest != null && latest.getStatus() == SellerApplicationStatus.PENDING) {
            ra.addFlashAttribute("infoMessage", "Bạn đã có một hồ sơ đang ở trạng thái Chờ duyệt. Hệ thống không tạo thêm đơn trùng.");
            return "redirect:/seller-register";
        }

        // Lưu trước các ảnh hợp lệ vào existingImageUrl để không mất ảnh nếu có lỗi validate ở trường khác
        if (form.getProducts() != null) {
            for (int i = 0; i < form.getProducts().size(); i++) {
                SellerApplicationProductForm pf = form.getProducts().get(i);
                MultipartFile file = (productImages != null && i < productImages.size()) ? productImages.get(i) : null;
                if (file != null && !file.isEmpty()) {
                    try {
                        String savedUrl = fileStorageUtil.store(file, "seller-applications", uploadDir);
                        pf.setExistingImageUrl(savedUrl);
                    } catch (IOException ex) {
                        binding.rejectValue("products[" + i + "].existingImageUrl", "invalid.image", ex.getMessage());
                    }
                } else if (pf.getExistingImageUrl() == null || pf.getExistingImageUrl().isBlank()) {
                    binding.rejectValue("products[" + i + "].existingImageUrl", "required.image",
                            "Vui lòng tải lên ảnh minh họa cho sản phẩm");
                }
            }
        }

        if (binding.hasErrors()) {
            model.addAttribute("errorMessage", "Vui lòng kiểm tra và hoàn thiện các trường được đánh dấu lỗi.");
            prepareViewModel(model, me, latest, true);
            return "user/seller-register";
        }

        try {
            // Truyền null cho productImages vì ảnh đã được lưu vào existingImageUrl ở bước trên
            SellerApplicationService.SubmitOutcome outcome = applicationService.submitOrResubmit(me, form, null);
            if (outcome.duplicatePending()) {
                ra.addFlashAttribute("infoMessage", "Hồ sơ của bạn đã được ghi nhận trước đó và đang ở trạng thái Chờ duyệt.");
            } else {
                ra.addFlashAttribute("successMessage",
                        "Đã gửi hồ sơ đăng ký người bán thành công! Hồ sơ hiện đang ở trạng thái Chờ duyệt.");
            }
            return "redirect:/seller-register";
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            prepareViewModel(model, me, latest, true);
            return "user/seller-register";
        } catch (Exception ex) {
            log.error("Lỗi khi nộp hồ sơ người bán của userId={}", me.getId(), ex);
            model.addAttribute("errorMessage", "Không thể gửi hồ sơ lúc này. Vui lòng kiểm tra lại dữ liệu và thử lại.");
            prepareViewModel(model, me, latest, true);
            return "user/seller-register";
        }
    }

    /** Cho phép người sở hữu (hoặc Admin) xem chi tiết hồ sơ của mình theo ID. */
    @GetMapping("/seller-register/{id}")
    public String detailOwn(@PathVariable Long id, Model model) {
        User me = currentUser.require();
        SellerApplication app = applicationService.getForOwnerOrAdmin(id, me);
        prepareViewModel(model, me, app, false);
        if (!model.containsAttribute("sellerAppForm")) {
            model.addAttribute("sellerAppForm", applicationService.prepareFormForUser(me));
        }
        return "user/seller-register";
    }

    private void prepareViewModel(Model model, User me, SellerApplication latest, boolean showForm) {
        model.addAttribute("me", me);
        model.addAttribute("latestApp", latest);
        model.addAttribute("showForm", showForm);
        model.addAttribute("categories", categoryService.findAllActive());
        model.addAttribute("histories", latest != null ? applicationService.getHistories(latest.getId()) : List.of());
        model.addAttribute("unreadMessages", messageService.unreadCount(me.getId()));
        model.addAttribute("unreadNotifications", notificationService.unreadCount(me.getId()));
    }
}

