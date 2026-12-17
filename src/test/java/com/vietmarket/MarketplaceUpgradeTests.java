package com.vietmarket;

import com.vietmarket.config.BootContextHolder;
import com.vietmarket.repository.SystemStateRepository;
import com.vietmarket.service.MarketplaceSettings;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:upgrade_test;MODE=MySQL;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER,ORDER",
        "vietmarket.demo-products.enabled=false",
        "vietmarket.test-accounts.enabled=true",
        "vietmarket.test-accounts.password=UpgradeTest2026!"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MarketplaceUpgradeTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MarketplaceSettings marketplaceSettings;

    @Autowired
    private SystemStateRepository systemStateRepository;

    @BeforeEach
    void cleanSettings() {
        systemStateRepository.deleteAll();
    }

    private MockHttpSession loginAs(String email) throws Exception {
        MockHttpSession session = (MockHttpSession) mockMvc.perform(post("/login").with(csrf())
                        .param("email", email)
                        .param("password", "UpgradeTest2026!"))
                .andExpect(redirectedUrl("/"))
                .andReturn().getRequest().getSession(false);
        assertNotNull(session);
        session.setAttribute(BootContextHolder.SESSION_KEY, BootContextHolder.BOOT_ID);
        return session;
    }

    @Test
    void marketplaceSettings_updatesHeaderFooterAndGoogleMaps_andRejectsInvalidInput() throws Exception {
        // Khi chưa cấu hình địa chỉ/bản đồ: không tự bịa địa chỉ giả và không render iframe
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("123 Nguyễn Huệ, Quận 1, TP.HCM"))))
                .andExpect(content().string(containsString("Địa chỉ liên hệ chưa được cấu hình")));

        MockHttpSession admin = loginAs("admin@example.com");

        // Từ chối URL Google Maps không hợp lệ (ví dụ javascript: hoặc domain lạ)
        mockMvc.perform(post("/admin/marketplace-settings").with(csrf()).session(admin)
                        .param("phone", "1900 9999")
                        .param("email", "cskh@vietmarket.vn")
                        .param("contactAddress", "Số 1 Đại Cồ Việt, Hà Nội")
                        .param("announcement", "Khuyến mãi cuối tuần")
                        .param("announcementPresent", "true")
                        .param("announcementEnabled", "true")
                        .param("mapEmbedUrl", "https://evil.example.com/embed"))
                .andExpect(redirectedUrl("/admin/marketplace-settings"))
                .andExpect(flash().attributeExists("errorMessage"));

        // Lưu hợp lệ kèm thẻ <iframe> Google Maps -> trích xuất src an toàn & hiển thị ở header + footer
        mockMvc.perform(post("/admin/marketplace-settings").with(csrf()).session(admin)
                        .param("phone", "1900 9999")
                        .param("email", "cskh@vietmarket.vn")
                        .param("contactAddress", "Số 1 Đại Cồ Việt, Hà Nội")
                        .param("announcement", "Thông báo toàn sàn mới")
                        .param("announcementPresent", "true")
                        .param("announcementEnabled", "true")
                        .param("mapEmbedUrl", "<iframe src=\"https://www.google.com/maps/embed?pb=!1m18!1m12!1m3\" width=\"600\"></iframe>"))
                .andExpect(redirectedUrl("/admin/marketplace-settings"))
                .andExpect(flash().attributeExists("successMessage"));

        var saved = marketplaceSettings.publicSettings();
        assertEquals("1900 9999", saved.phone());
        assertEquals("cskh@vietmarket.vn", saved.email());
        assertEquals("Số 1 Đại Cồ Việt, Hà Nội", saved.contactAddress());
        assertTrue(saved.announcementEnabled());
        assertEquals("https://www.google.com/maps/embed?pb=!1m18!1m12!1m3", saved.mapEmbedUrl());

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("1900 9999")))
                .andExpect(content().string(containsString("cskh@vietmarket.vn")))
                .andExpect(content().string(containsString("Số 1 Đại Cồ Việt, Hà Nội")))
                .andExpect(content().string(containsString("Thông báo toàn sàn mới")))
                .andExpect(content().string(containsString("loading=\"lazy\"")))
                .andExpect(content().string(containsString("Xem đường đi")));

        // Tắt hiển thị thông báo trên header nhưng vẫn giữ nội dung
        mockMvc.perform(post("/admin/marketplace-settings").with(csrf()).session(admin)
                        .param("phone", "1900 9999")
                        .param("email", "cskh@vietmarket.vn")
                        .param("contactAddress", "Số 1 Đại Cồ Việt, Hà Nội")
                        .param("announcement", "Thông báo toàn sàn mới")
                        .param("announcementPresent", "true")
                        .param("mapEmbedUrl", ""))
                .andExpect(redirectedUrl("/admin/marketplace-settings"));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Thông báo toàn sàn mới"))))
                .andExpect(content().string(containsString("https://maps.google.com/maps?q=")));
    }

    @Test
    void accountDropdownAndManagementRoutesRespectAllRolePermissions() throws Exception {
        // Khách chưa đăng nhập: thấy menu dropdown khách & nút Google login/register
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đăng nhập bằng Google")))
                .andExpect(content().string(not(containsString("href=\"/admin\""))));
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đăng nhập bằng Google")));
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đăng ký bằng Google")));
        mockMvc.perform(get("/auth/google"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?google=unconfigured"));

        // Khách hàng / Người mua: không truy cập được /admin/** và /cs/**
        MockHttpSession customer = loginAs("customer1@example.com");
        mockMvc.perform(get("/").session(customer))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đơn hàng của tôi")))
                .andExpect(content().string(not(containsString("href=\"/admin\""))))
                .andExpect(content().string(not(containsString("href=\"/cs\""))));
        mockMvc.perform(get("/admin/marketplace-settings").session(customer)).andExpect(status().isForbidden());
        mockMvc.perform(get("/cs/account-requests").session(customer)).andExpect(status().isForbidden());

        // Nhân viên CSKH: vào được /cs/** nhưng bị chặn /admin/**
        MockHttpSession support = loginAs("support@example.com");
        mockMvc.perform(get("/cs").session(support)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Hiệu suất nhân viên CSKH")))
                .andExpect(content().string(not(containsString("href=\"/cs/reports\""))));
        mockMvc.perform(get("/cs/account-requests").session(support)).andExpect(redirectedUrl("/cs/customers"));
        mockMvc.perform(get("/cs/product-reports").session(support)).andExpect(status().isOk());
        mockMvc.perform(get("/cs/reports").session(support)).andExpect(redirectedUrl("/cs#thong-ke"));
        mockMvc.perform(get("/admin/marketplace-settings").session(support)).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/support/staff").session(support)).andExpect(status().isForbidden());

        // Admin: vào được toàn bộ trang quản trị đã chuẩn hóa
        MockHttpSession admin = loginAs("admin@example.com");
        mockMvc.perform(get("/admin").session(admin).param("period", "month"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đơn hàng theo trạng thái")))
                .andExpect(content().string(containsString("Sản phẩm theo danh mục")))
                .andExpect(content().string(not(containsString("href=\"/admin/stats\""))));
        mockMvc.perform(get("/admin/stats").session(admin)).andExpect(redirectedUrl("/admin#thong-ke"));
        mockMvc.perform(get("/admin/account-requests").session(admin)).andExpect(redirectedUrl("/admin/users"));
        for (String route : java.util.List.of(
                "/admin", "/admin/marketplace-settings", "/admin/marketplace-policy",
                "/admin/users", "/admin/seller-applications", "/admin/stores",
                "/admin/support/staff", "/admin/support/staff/new", "/admin/support/tickets", "/admin/support/complaints",
                "/admin/categories", "/admin/products", "/admin/product-reports",
                "/admin/orders", "/admin/exchanges", "/admin/conversations", "/admin/reviews",
                "/admin/notifications", "/admin/engagement", "/admin/audit-logs")) {
            mockMvc.perform(get(route).session(admin)).andExpect(status().isOk());
        }
    }
}
