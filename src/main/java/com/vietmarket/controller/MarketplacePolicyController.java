package com.vietmarket.controller;

import com.vietmarket.entity.SystemState;
import com.vietmarket.repository.SystemStateRepository;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.AdminAuditService;
import com.vietmarket.service.MarketplaceSettings;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class MarketplacePolicyController {
    private static final String SALE_POLICY = "MARKETPLACE_SALE_POLICY";
    private static final String RETURN_POLICY = "MARKETPLACE_RETURN_POLICY";

    private final SystemStateRepository settings;
    private final CurrentUser currentUser;
    private final AdminAuditService audit;
    private final MarketplaceSettings marketplaceSettings;

    @GetMapping("/admin/marketplace-settings")
    public String settings(Model model) {
        model.addAttribute("settings", marketplaceSettings.publicSettings());
        return "admin/marketplace-settings";
    }

    @Transactional
    @PostMapping("/admin/marketplace-settings")
    public String updateSettings(@RequestParam String phone,
                                 @RequestParam(defaultValue = "") String email,
                                 @RequestParam(defaultValue = "") String contactAddress,
                                 @RequestParam(defaultValue = "") String announcement,
                                 @RequestParam(required = false) Boolean announcementEnabled,
                                 @RequestParam(defaultValue = "false") boolean announcementPresent,
                                 @RequestParam(defaultValue = "") String mapEmbedUrl,
                                 RedirectAttributes redirect) {
        boolean showBanner = announcementPresent ? Boolean.TRUE.equals(announcementEnabled) : true;
        var result = marketplaceSettings.savePublicSettings(
                phone, email, contactAddress, announcement, showBanner, mapEmbedUrl);
        if (result.ok()) {
            audit.record(currentUser.require(), "UPDATE_MARKETPLACE_SETTINGS", "SETTING", "PUBLIC_CONTACT",
                    "Cập nhật cấu hình liên hệ, thông báo và bản đồ VietMarket");
            redirect.addFlashAttribute("successMessage", "Đã lưu cấu hình VietMarket thành công.");
        } else {
            redirect.addFlashAttribute("errorMessage", result.errorMessage());
        }
        return "redirect:/admin/marketplace-settings";
    }

    @GetMapping({"/policies", "/admin/marketplace-policy"})
    public String view(Model model, jakarta.servlet.http.HttpServletRequest request) {
        model.addAttribute("salePolicy", value(SALE_POLICY));
        model.addAttribute("returnPolicy", value(RETURN_POLICY));
        model.addAttribute("editing", request.getRequestURI().equals(request.getContextPath() + "/admin/marketplace-policy"));
        return "admin/marketplace-policy";
    }

    @Transactional
    @PostMapping("/admin/marketplace-policy")
    public String save(@RequestParam String salePolicy, @RequestParam String returnPolicy,
                       RedirectAttributes redirect) {
        if (salePolicy.strip().length() > 255 || returnPolicy.strip().length() > 255) {
            redirect.addFlashAttribute("errorMessage", "Mỗi nội dung chính sách tối đa 255 ký tự.");
        } else {
            settings.save(new SystemState(SALE_POLICY, salePolicy.strip()));
            settings.save(new SystemState(RETURN_POLICY, returnPolicy.strip()));
            audit.record(currentUser.require(), "UPDATE_MARKETPLACE_POLICY", "SETTING", SALE_POLICY, "Cập nhật chính sách mua bán và đổi trả");
            redirect.addFlashAttribute("successMessage", "Đã cập nhật chính sách.");
        }
        return "redirect:/admin/marketplace-policy";
    }

    private String value(String key) {
        return settings.findById(key).map(SystemState::getStateValue).orElse("");
    }
}
