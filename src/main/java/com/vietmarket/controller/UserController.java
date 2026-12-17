package com.vietmarket.controller;

import com.vietmarket.dto.ProfileForm;
import com.vietmarket.dto.ReviewForm;
import com.vietmarket.entity.Favorite;
import com.vietmarket.entity.User;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.*;
import com.vietmarket.util.Provinces;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Hồ sơ cá nhân, yêu thích, đánh giá, thông báo.
 */
@Controller
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final FavoriteService favoriteService;
    private final ReviewService reviewService;
    private final OrderService orderService;
    private final NotificationService notificationService;
    private final MessageService messageService;
    private final AddressService addressService;
    private final ProductService productService;
    private final SellerApplicationService sellerApplicationService;
    private final CurrentUser currentUser;
    private final com.vietmarket.util.FileStorageUtil fileStorage;

    @Value("${vietmarket.upload-dir:uploads}")
    private String uploadDir;

    /** Trang hồ sơ cá nhân. */
    @GetMapping("/profile")
    public String profile(Model model) {
        User me = currentUser.require();
        if (!model.containsAttribute("profileForm")) {
            ProfileForm form = new ProfileForm();
            form.setFullName(me.getFullName());
            form.setEmail(me.getEmail());
            form.setPhone(me.getPhone());
            form.setProvince(me.getProvince());
            model.addAttribute("profileForm", form);
        }
        model.addAttribute("me", me);
        model.addAttribute("currentUser", me);
        model.addAttribute("provinces", Provinces.ALL);
        model.addAttribute("addresses", addressService.ofUser(me.getId()));
        model.addAttribute("favoriteCount", favoriteService.countOf(me.getId()));
        model.addAttribute("orderCount", orderService.ofBuyer(me.getId()).size());
        model.addAttribute("productCount", productService.countOfSeller(me.getId()));
        model.addAttribute("rating", reviewService.reputationOf(me.getId()));
        model.addAttribute("sellerApplication", sellerApplicationService.findLatestOfUser(me.getId()).orElse(null));
        addBadges(model);
        return "user/profile";
    }

    /** Cập nhật hồ sơ. */
    @PostMapping("/profile")
    public String updateProfile(@Valid @ModelAttribute("profileForm") ProfileForm form,
                                BindingResult binding,
                                Model model,
                                RedirectAttributes ra) {
        User me = currentUser.require();
        if (binding.hasErrors()) {
            model.addAttribute("me", me);
            model.addAttribute("currentUser", me);
            model.addAttribute("provinces", Provinces.ALL);
            model.addAttribute("addresses", addressService.ofUser(me.getId()));
            model.addAttribute("favoriteCount", favoriteService.countOf(me.getId()));
            model.addAttribute("orderCount", orderService.ofBuyer(me.getId()).size());
            model.addAttribute("productCount", productService.countOfSeller(me.getId()));
            model.addAttribute("rating", reviewService.reputationOf(me.getId()));
            model.addAttribute("sellerApplication", sellerApplicationService.findLatestOfUser(me.getId()).orElse(null));
            addBadges(model);
            return "user/profile";
        }
        try {
            userService.updateProfile(me.getId(), form);
            ra.addFlashAttribute("successMessage", "Cập nhật hồ sơ thành công!");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/profile";
    }

    /**
     * Đổi mật khẩu từ trang hồ sơ cá nhân.
     * Phải kiểm tra mật khẩu hiện tại trước khi cho đổi (chống người khác ngồi cùng máy).
     */
    @PostMapping("/profile/change-password")
    public String changePassword(@RequestParam String currentPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 RedirectAttributes ra) {
        User me = currentUser.require();
        try {
            userService.changePassword(me.getId(), currentPassword, newPassword, confirmPassword);
            ra.addFlashAttribute("successMessage", "Đổi mật khẩu thành công!");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/profile";
    }

    /** Đánh dấu tất cả thông báo là đã đọc. */
    @PostMapping("/notifications/{id}/open")
    public String openNotification(@PathVariable Long id) {
        return "redirect:" + notificationService.open(id, currentUser.require());
    }

    @PostMapping("/notifications/read-all")
    public String markAllNotificationsRead(RedirectAttributes ra) {
        User me = currentUser.require();
        notificationService.markAllRead(me.getId());
        ra.addFlashAttribute("successMessage", "Đã đánh dấu tất cả thông báo là đã đọc.");
        return "redirect:/notifications";
    }

    /** Tải ảnh đại diện. */
    @PostMapping("/profile/avatar")
    public String uploadAvatar(@RequestParam("avatarFile") MultipartFile file, RedirectAttributes ra) {
        User me = currentUser.require();
        try {
            if (file == null || file.isEmpty()) {
                throw new BusinessException("Vui lòng chọn một ảnh");
            }
            String url = fileStorage.store(file, "avatars", uploadDir);
            userService.updateAvatar(me.getId(), url);
            ra.addFlashAttribute("successMessage", "Đã cập nhật ảnh đại diện.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", "Không tải được ảnh: " + ex.getMessage());
        }
        return "redirect:/profile";
    }

    /** Danh sách sản phẩm yêu thích. */
    @GetMapping("/favorites")
    public String favorites(Model model) {
        User me = currentUser.require();
        List<Favorite> favorites = favoriteService.ofUser(me.getId());
        model.addAttribute("favorites", favorites);
        // Template duyệt theo danh sách sản phẩm nên tách sẵn ra đây
        model.addAttribute("products", favorites.stream().map(Favorite::getProduct).toList());
        addBadges(model);
        return "user/favorites";
    }

    /** Gửi đánh giá cho một đơn hàng đã hoàn tất. */
    @PostMapping("/reviews")
    public String createReview(@Valid @ModelAttribute ReviewForm form,
                               BindingResult binding,
                               RedirectAttributes ra) {
        User me = currentUser.require();
        if (binding.hasErrors()) {
            ra.addFlashAttribute("errorMessage", "Vui lòng chọn số sao từ 1 đến 5.");
            return "redirect:/orders/" + form.getOrderId();
        }
        try {
            reviewService.create(form, me);
            ra.addFlashAttribute("successMessage", "Cảm ơn bạn đã đánh giá!");
        } catch (BusinessException | com.vietmarket.exception.ForbiddenException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/orders/" + form.getOrderId();
    }

    /** Danh sách đánh giá do chính người dùng viết. */
    @GetMapping("/reviews")
    public String myReviews(Model model) {
        User me = currentUser.require();
        model.addAttribute("reviews", reviewService.ofReviewer(me.getId()));
        model.addAttribute("me", me);
        addBadges(model);
        return "user/reviews";
    }

    /** Xóa một đánh giá của chính mình. */
    @PostMapping("/reviews/{id}/delete")
    public String deleteReview(@PathVariable Long id, RedirectAttributes ra) {
        try {
            reviewService.delete(id, currentUser.require());
            ra.addFlashAttribute("successMessage", "Đã xóa đánh giá.");
        } catch (BusinessException | com.vietmarket.exception.ForbiddenException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/reviews";
    }

    /** Quản lý địa chỉ nhận hàng. */
    @GetMapping("/addresses")
    public String addresses(Model model) {
        User me = currentUser.require();
        model.addAttribute("addresses", addressService.ofUser(me.getId()));
        model.addAttribute("provinces", Provinces.ALL);
        addBadges(model);
        return "user/addresses";
    }

    /** Thêm địa chỉ mới. */
    @PostMapping("/addresses")
    public String addAddress(@RequestParam String fullName,
                             @RequestParam String phone,
                             @RequestParam String province,
                             @RequestParam(required = false) String ward,
                             @RequestParam String detail,
                             @RequestParam(defaultValue = "false") boolean defaultAddress,
                             RedirectAttributes ra) {
        User me = currentUser.require();
        try {
            addressService.create(me, fullName, phone, province, ward, detail, defaultAddress);
            ra.addFlashAttribute("successMessage", "Đã thêm địa chỉ mới.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/addresses";
    }

    /** Xóa địa chỉ. */
    @PostMapping("/addresses/{id}/delete")
    public String deleteAddress(@PathVariable Long id, RedirectAttributes ra) {
        User me = currentUser.require();
        try {
            addressService.delete(id, me);
            ra.addFlashAttribute("successMessage", "Đã xóa địa chỉ.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/addresses";
    }

    /** Đặt một địa chỉ làm mặc định. */
    @PostMapping("/addresses/{id}/default")
    public String setDefaultAddress(@PathVariable Long id, RedirectAttributes ra) {
        User me = currentUser.require();
        try {
            addressService.setDefault(id, me);
            ra.addFlashAttribute("successMessage", "Đã đặt làm địa chỉ mặc định.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/addresses";
    }

    /** Bật/tắt yêu thích bằng form thường (dự phòng khi JavaScript bị tắt). */
    @PostMapping("/favorites/{productId}/toggle")
    public String toggleFavorite(@PathVariable Long productId,
                                 @RequestParam(required = false) String redirect,
                                 RedirectAttributes ra) {
        User me = currentUser.require();
        try {
            boolean added = favoriteService.toggle(me, productId);
            ra.addFlashAttribute("successMessage",
                    added ? "Đã thêm vào danh sách yêu thích." : "Đã bỏ khỏi danh sách yêu thích.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:" + (redirect == null || redirect.isBlank() ? "/favorites" : redirect);
    }

    /** Trang thông báo. */
    @GetMapping("/notifications")
    public String notifications(Model model) {
        User me = currentUser.require();
        model.addAttribute("notifications", notificationService.latestOf(me.getId()));
        addBadges(model);
        return "user/notifications";
    }

    /** API JSON trả danh sách thông báo gần đây cho dropdown chuông trên header. */
    @GetMapping("/notifications/recent")
    @ResponseBody
    public org.springframework.http.ResponseEntity<java.util.Map<String, Object>> recentNotifications() {
        User me = currentUser.require();
        var fmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM HH:mm");
        var items = notificationService.latestHeaderOf(me.getId()).stream()
                .map(n -> java.util.Map.<String, Object>of(
                        "id", n.getId(),
                        "title", n.getTitle() == null ? "" : n.getTitle(),
                        "content", n.getContent() == null ? "" : n.getContent(),
                        "link", n.getLink() == null ? "" : n.getLink(),
                        "read", n.isRead(),
                        "createdAt", n.getCreatedAt() == null ? "" : n.getCreatedAt().format(fmt)
                ))
                .toList();
        return org.springframework.http.ResponseEntity.ok()
                .cacheControl(org.springframework.http.CacheControl.noStore())
                .body(java.util.Map.of(
                        "unreadCount", notificationService.unreadCount(me.getId()),
                        "items", items
                ));
    }

    private void addBadges(Model model) {
        var user = currentUser.get();
        if (user != null) {
            model.addAttribute("unreadMessages", messageService.unreadCount(user.getId()));
            model.addAttribute("unreadNotifications", notificationService.unreadCount(user.getId()));
        }
    }
}
