package com.vietmarket;

import com.vietmarket.config.BootContextHolder;
import com.vietmarket.config.LocalDatabaseResetter;
import com.vietmarket.entity.*;
import com.vietmarket.repository.*;
import com.vietmarket.service.SellerApplicationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SellerApplicationWorkflowAndBadgesTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private LocalDatabaseResetter localDatabaseResetter;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private SellerApplicationRepository sellerApplicationRepository;
    @Autowired private SellerApplicationService sellerApplicationService;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private ProductReportRepository productReportRepository;

    private User admin;
    private User disabledAdmin;
    private User applicant;
    private User buyer;
    private User csStaff;
    private Category category;

    @BeforeEach
    void setup() throws Exception {
        localDatabaseResetter.resetDatabaseAndSeedMinimal(false);

        admin = registerApproved("Admin Chính", "admin.main@vietmarket.vn", "0901000001", "ADMIN");
        disabledAdmin = registerApproved("Admin Bị Khóa", "admin.locked@vietmarket.vn", "0901000002", "ADMIN");
        disabledAdmin.setEnabled(false);
        disabledAdmin = userRepository.saveAndFlush(disabledAdmin);

        applicant = registerApproved("Trần Minh Khôi", "khoi.seller@vietmarket.vn", "0912000001", "CUSTOMER");
        buyer = registerApproved("Lê Thu Hà", "ha.buyer@vietmarket.vn", "0912000002", "CUSTOMER");
        csStaff = registerApproved("Phạm CSKH", "cs.staff@vietmarket.vn", "0912000003", "CUSTOMER_SERVICE");

        // Tài khoản khách mới đăng ký hoạt động ngay
        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", "Đỗ Khách Mới")
                        .param("email", "new.user@vietmarket.vn")
                        .param("phone", "0912000004")
                        .param("password", "User@123")
                        .param("confirmPassword", "User@123")
                        .param("province", "Hà Nội"))
                .andExpect(status().is3xxRedirection());
        User newCustomer = userRepository.findByEmail("new.user@vietmarket.vn").orElseThrow();
        assertEquals(AccountStatus.APPROVED, newCustomer.getAccountStatus());

        mockMvc.perform(post("/admin/categories").with(csrf())
                        .param("name", "Đồ gia dụng")
                        .param("icon", "bi-house")
                        .session(loginAs(admin.getEmail())))
                .andExpect(status().is3xxRedirection());
        category = categoryRepository.findAll().get(0);
    }

    private User registerApproved(String name, String email, String phone, String roleName) throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", name)
                        .param("email", email)
                        .param("phone", phone)
                        .param("password", "User@123")
                        .param("confirmPassword", "User@123")
                        .param("province", "TP. Hồ Chí Minh"))
                .andExpect(status().is3xxRedirection());
        User u = userRepository.findByEmail(email).orElseThrow();
        u.setAccountStatus(AccountStatus.APPROVED);
        u.setRole(roleRepository.findByName(roleName).orElseThrow());
        return userRepository.saveAndFlush(u);
    }

    private MockHttpSession loginAs(String email) throws Exception {
        MockHttpSession session = (MockHttpSession) mockMvc.perform(post("/login").with(csrf())
                        .param("email", email)
                        .param("password", "User@123"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getRequest().getSession(false);
        assertNotNull(session);
        session.setAttribute(BootContextHolder.SESSION_KEY, BootContextHolder.BOOT_ID);
        return session;
    }

    private MockMultipartFile validPng() {
        byte[] pngHeader = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01, 0x02};
        return new MockMultipartFile("productImages", "sample.png", "image/png", pngHeader);
    }

    @Test
    void fullSellerApplicationNotificationSidebarBadgesAndApprovalFlow() throws Exception {
        MockHttpSession adminSession = loginAs(admin.getEmail());
        MockHttpSession applicantSession = loginAs(applicant.getEmail());
        MockHttpSession csSession = loginAs(csStaff.getEmail());

        // CSKH không được đăng ký làm người bán
        mockMvc.perform(get("/seller-register").session(csSession))
                .andExpect(status().isForbidden());

        // Trước khi có hồ sơ người bán: adminApplications = 0, adminUsersTotal = 0
        mockMvc.perform(get("/work-counts").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adminAccounts").doesNotExist())
                .andExpect(jsonPath("$.adminApplications").value(0))
                .andExpect(jsonPath("$.adminUsersTotal").value(0));

        // 1. Người dùng gửi hồ sơ đăng ký người bán
        mockMvc.perform(multipart("/seller-register")
                        .file(validPng()).with(csrf())
                        .session(applicantSession)
                        .param("sellerFullName", "Trần Minh Khôi")
                        .param("sellerEmail", applicant.getEmail())
                        .param("sellerPhone", "0912000001")
                        .param("sellerAddress", "10 Nguyễn Huệ, Quận 1, TP. Hồ Chí Minh")
                        .param("storeName", "Khoi Home Decor")
                        .param("storeDescription", "Chuyên cung cấp đồ gia dụng thông minh và trang trí nội thất.")
                        .param("businessAddress", "10 Nguyễn Huệ, Quận 1, TP. Hồ Chí Minh")
                        .param("products[0].name", "Đèn bàn học chống cận LED")
                        .param("products[0].categoryId", String.valueOf(category.getId()))
                        .param("products[0].description", "Đèn LED 3 chế độ ánh sáng bảo vệ mắt, bảo hành 12 tháng.")
                        .param("products[0].price", "320000")
                        .param("products[0].quantity", "12"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/seller-register"));

        // Gửi lặp lại lần 2 khi đang PENDING -> không tạo đơn trùng và không tạo thông báo trùng
        mockMvc.perform(multipart("/seller-register")
                        .file(validPng()).with(csrf())
                        .session(applicantSession)
                        .param("sellerFullName", "Trần Minh Khôi")
                        .param("sellerEmail", applicant.getEmail())
                        .param("sellerPhone", "0912000001")
                        .param("sellerAddress", "10 Nguyễn Huệ, Quận 1, TP. Hồ Chí Minh")
                        .param("storeName", "Khoi Home Decor")
                        .param("storeDescription", "Chuyên cung cấp đồ gia dụng thông minh và trang trí nội thất.")
                        .param("businessAddress", "10 Nguyễn Huệ, Quận 1, TP. Hồ Chí Minh")
                        .param("products[0].name", "Đèn bàn học chống cận LED")
                        .param("products[0].categoryId", String.valueOf(category.getId()))
                        .param("products[0].description", "Đèn LED 3 chế độ ánh sáng bảo vệ mắt, bảo hành 12 tháng.")
                        .param("products[0].price", "320000")
                        .param("products[0].quantity", "12"))
                .andExpect(status().is3xxRedirection());

        List<SellerApplication> apps = sellerApplicationRepository.findByUserIdOrderByCreatedAtDesc(applicant.getId());
        assertEquals(1, apps.size());
        SellerApplication app = apps.get(0);
        assertEquals(SellerApplicationStatus.PENDING, app.getStatus());

        // Chỉ Admin đang hoạt động nhận đúng 1 thông báo trỏ tới /admin/seller-applications/{id}
        List<Notification> adminNotifs = notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(admin.getId());
        assertEquals(1, adminNotifs.size());
        assertEquals("/admin/seller-applications/" + app.getId(), adminNotifs.get(0).getLink());
        assertFalse(adminNotifs.get(0).isRead());
        assertTrue(notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(disabledAdmin.getId()).isEmpty());

        // 2. Kiểm tra bộ đếm từ DB, sidebar Admin, header bell & Dashboard
        mockMvc.perform(get("/work-counts").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adminAccounts").doesNotExist())
                .andExpect(jsonPath("$.adminApplications").value(1))
                .andExpect(jsonPath("$.adminUsersTotal").value(1))
                .andExpect(jsonPath("$.notifications").value(1));

        mockMvc.perform(get("/admin").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Xét duyệt đăng ký tài khoản"))))
                .andExpect(content().string(containsString("Xét duyệt đăng ký người bán")))
                .andExpect(content().string(containsString("Quản lý tài khoản")))
                .andExpect(content().string(containsString("Hồ sơ người bán")))
                .andExpect(content().string(containsString("Quản lý gian hàng")))
                .andExpect(content().string(containsString("data-vm-count=\"adminUsersTotal\"")))
                .andExpect(content().string(containsString("vm-side-badge-red")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Tài khoản chờ duyệt"))))
                .andExpect(content().string(containsString("Hồ sơ người bán chờ duyệt")))
                .andExpect(content().string(containsString("Khoi Home Decor")));

        // Kiểm tra chuông thông báo trên header & API /notifications/recent
        mockMvc.perform(get("/notifications/recent").session(adminSession).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1))
                .andExpect(jsonPath("$.items[0].link").value("/admin/seller-applications/" + app.getId()));

        // Admin nhấn thông báo -> đánh dấu đã đọc & chuyển đúng tới chi tiết hồ sơ
        mockMvc.perform(post("/notifications/" + adminNotifs.get(0).getId() + "/open").with(csrf())
                        .session(adminSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/seller-applications/" + app.getId()));
        assertTrue(notificationRepository.findById(adminNotifs.get(0).getId()).orElseThrow().isRead());

        // Admin xem trang chi tiết hồ sơ -> đầy đủ thông tin người đăng ký & sản phẩm mẫu
        mockMvc.perform(get("/admin/seller-applications/" + app.getId()).session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Trần Minh Khôi")))
                .andExpect(content().string(containsString("Khoi Home Decor")))
                .andExpect(content().string(containsString("Đèn bàn học chống cận LED")))
                .andExpect(content().string(containsString("Đồ gia dụng")));

        // Kiểm tra quyền truy cập backend: CUSTOMER & CSKH bị chặn 403
        mockMvc.perform(get("/admin/seller-applications").session(loginAs(buyer.getEmail())))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/seller-applications/" + app.getId() + "/approve").with(csrf())
                        .session(csSession))
                .andExpect(status().isForbidden());

        // 3. Từ chối thiếu lý do -> không đổi trạng thái, bộ đếm giữ nguyên
        mockMvc.perform(post("/admin/seller-applications/" + app.getId() + "/reject").with(csrf())
                        .param("reason", "abc")
                        .session(adminSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));
        assertEquals(SellerApplicationStatus.PENDING,
                sellerApplicationRepository.findById(app.getId()).orElseThrow().getStatus());

        // Từ chối có lý do -> trạng thái REJECTED, applicant nhận thông báo, bộ đếm giảm về 0
        mockMvc.perform(post("/admin/seller-applications/" + app.getId() + "/reject").with(csrf())
                        .param("reason", "Ảnh sản phẩm mẫu chưa rõ tem nhãn.")
                        .session(adminSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));

        assertEquals(SellerApplicationStatus.REJECTED,
                sellerApplicationRepository.findById(app.getId()).orElseThrow().getStatus());
        List<Notification> applicantNotifs = notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(applicant.getId());
        assertEquals(1, applicantNotifs.size());
        assertTrue(applicantNotifs.get(0).getContent().contains("Ảnh sản phẩm mẫu chưa rõ tem nhãn."));

        mockMvc.perform(get("/work-counts").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adminApplications").value(0))
                .andExpect(jsonPath("$.adminUsersTotal").value(0));

        // Khi adminApplications == 0 -> badge bên cạnh mục Xét duyệt đăng ký người bán tự ẩn (hidden)
        mockMvc.perform(get("/admin").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-vm-count=\"adminApplications\" hidden")));

        // 4. Người dùng chỉnh sửa và nộp lại -> PENDING, Admin nhận thông báo mới, bộ đếm tăng lại
        String existingUrl = sellerApplicationService.getForOwnerOrAdmin(app.getId(), applicant)
                .getProducts().get(0).getImageUrl();
        mockMvc.perform(multipart("/seller-register").with(csrf())
                        .session(applicantSession)
                        .param("sellerFullName", "Trần Minh Khôi")
                        .param("sellerEmail", applicant.getEmail())
                        .param("sellerPhone", "0912000001")
                        .param("sellerAddress", "10 Nguyễn Huệ, Quận 1, TP. Hồ Chí Minh")
                        .param("storeName", "Khoi Home Decor")
                        .param("storeDescription", "Chuyên cung cấp đồ gia dụng thông minh và trang trí nội thất chính hãng.")
                        .param("businessAddress", "10 Nguyễn Huệ, Quận 1, TP. Hồ Chí Minh")
                        .param("products[0].name", "Đèn bàn học chống cận LED Pro")
                        .param("products[0].categoryId", String.valueOf(category.getId()))
                        .param("products[0].description", "Đèn LED 3 chế độ ánh sáng bảo vệ mắt, kèm ảnh thật rõ nét.")
                        .param("products[0].price", "350000")
                        .param("products[0].quantity", "15")
                        .param("products[0].existingImageUrl", existingUrl))
                .andExpect(status().is3xxRedirection());

        assertEquals(2, notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(admin.getId()).size());
        mockMvc.perform(get("/work-counts").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adminApplications").value(1))
                .andExpect(jsonPath("$.adminUsersTotal").value(1));

        // 5. Admin phê duyệt -> cấp quyền người bán, bộ đếm hồ sơ người bán về 0, /admin/stores chỉ hiện gian hàng đã duyệt
        mockMvc.perform(post("/admin/seller-applications/" + app.getId() + "/approve").with(csrf())
                        .session(adminSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));

        User approvedApplicant = userRepository.findById(applicant.getId()).orElseThrow();
        assertTrue(approvedApplicant.isSellingApproved());
        assertTrue(approvedApplicant.isSeller());
        assertEquals("CUSTOMER", approvedApplicant.getRole().getName());

        mockMvc.perform(get("/work-counts").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adminApplications").value(0))
                .andExpect(jsonPath("$.adminUsersTotal").value(0));

        // Khi adminApplications == 0 -> badge bên cạnh mục Xét duyệt đăng ký người bán tự ẩn (hidden)
        mockMvc.perform(get("/admin").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-vm-count=\"adminApplications\" hidden")));

        mockMvc.perform(get("/admin/stores").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Khoi Home Decor")))
                .andExpect(content().string(not(containsString(buyer.getEmail()))));

        // 6. Kiểm tra bộ đếm sản phẩm chờ duyệt & báo cáo vi phạm
        Product pendingProd = new Product();
        pendingProd.setName("Nồi chiên không dầu");
        pendingProd.setSeller(approvedApplicant);
        pendingProd.setCategory(category);
        pendingProd.setPrice(new BigDecimal("1200000"));
        pendingProd.setQuantity(5);
        pendingProd.setStatus(ProductStatus.PENDING);
        pendingProd = productRepository.saveAndFlush(pendingProd);

        ProductReport report = new ProductReport();
        report.setProductId(pendingProd.getId());
        report.setReporterId(buyer.getId());
        report.setProductName(pendingProd.getName());
        report.setReason("Nghi vấn sai mô tả");
        productReportRepository.saveAndFlush(report);

        mockMvc.perform(get("/work-counts").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adminProducts").value(1))
                .andExpect(jsonPath("$.adminReports").value(1))
                .andExpect(jsonPath("$.adminCatalogTotal").value(2));
    }
}
