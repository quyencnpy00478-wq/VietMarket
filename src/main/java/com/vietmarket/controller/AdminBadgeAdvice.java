package com.vietmarket.controller;

import com.vietmarket.entity.SellerApplicationStatus;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.MessageService;
import com.vietmarket.service.NotificationService;
import com.vietmarket.service.SellerApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(assignableTypes = {AdminController.class, AdminOperationsController.class})
@RequiredArgsConstructor
public class AdminBadgeAdvice {

    private final CurrentUser currentUser;
    private final MessageService messageService;
    private final NotificationService notificationService;
    private final SellerApplicationService sellerApplicationService;

    @ModelAttribute
    public void populateAdminBadges(Model model) {
        var user = currentUser.get();
        if (user != null) {
            model.addAttribute("unreadMessages", messageService.unreadCount(user.getId()));
            model.addAttribute("unreadNotifications", notificationService.unreadCount(user.getId()));
        }
        model.addAttribute("pendingSellerAppsBadge",
                sellerApplicationService.countByStatus(SellerApplicationStatus.PENDING));
    }

    public static String maskPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return "—";
        }
        String clean = phone.trim();
        if (clean.length() <= 5) {
            return "***";
        }
        return clean.substring(0, 3) + "****" + clean.substring(clean.length() - 3);
    }

    public static String maskAddress(String detail, String ward, String district, String province) {
        StringBuilder sb = new StringBuilder();
        if (detail != null && !detail.isBlank()) {
            sb.append("*** ");
        }
        if (ward != null && !ward.isBlank()) {
            sb.append(ward).append(", ");
        }
        if (district != null && !district.isBlank()) {
            sb.append(district).append(", ");
        }
        if (province != null && !province.isBlank()) {
            sb.append(province);
        }
        String res = sb.toString().trim();
        return res.isEmpty() ? "—" : res;
    }
}

