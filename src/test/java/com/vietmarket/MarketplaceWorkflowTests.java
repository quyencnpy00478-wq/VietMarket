package com.vietmarket;

import com.vietmarket.config.BootContextHolder;
import com.vietmarket.config.LocalDatabaseResetter;
import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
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
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MarketplaceWorkflowTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LocalDatabaseResetter localDatabaseResetter;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private SellerApplicationRepository sellerApplicationRepository;

    @Autowired
    private SellerApplicationService sellerApplicationService;

    @Autowired
    private AdminAuditLogRepository adminAuditLogRepository;

    private User admin;
    private User applicant;
    private User buyerUser;
    private Category category;

    @BeforeEach
    void setupFreshRunData() throws Exception {
        localDatabaseResetter.resetDatabaseAndSeedMinimal(false);

        admin = registerViaHttp("Quản trị viên", "admin@vietmarket.vn", "0900000001");
        admin.setRole(roleRepository.findByName("ADMIN").orElseThrow());
        admin = userRepository.saveAndFlush(admin);

        applicant = registerViaHttp("Nguyễn Văn An", "an.nguyen@gmail.com", "0912345678");
        assertEquals("CUSTOMER", applicant.getRole().getName());

        buyerUser = registerViaHttp("Vũ Thu Hương", "huong.vu@gmail.com", "0967890123");
        assertEquals("CUSTOMER", buyerUser.getRole().getName());

        // Admin tạo danh mục đầu tiên trên hệ thống sạch
        mockMvc.perform(post("/admin/categories").with(csrf())
                        .param("name", "Điện thoại")
                        .param("icon", "bi-phone")
                        .session(loginAs(admin.getEmail())))
                .andExpect(status().is3xxRedirection());
        category = categoryRepository.findAll().get(0);
    }

    private User registerViaHttp(String name, String email, String phone) throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", name)
                        .param("email", email)
                        .param("phone", phone)
                        .param("password", "User@123")
                        .param("confirmPassword", "User@123")
                        .param("province", "Hà Nội"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        User created = userRepository.findByEmail(email).orElseThrow();
        created.setAccountStatus(AccountStatus.APPROVED);
        return userRepository.saveAndFlush(created);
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

    private MockMultipartFile validPng(String partName) {
        byte[] pngHeader = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01, 0x02};
        return new MockMultipartFile(partName, "sample-product.png", "image/png", pngHeader);
    }

    @Test
    void sellerRegistration_rejectResubmitApprove_andAllAdminRoutesWork() throws Exception {
        // 1. Tài khoản thường chưa được duyệt bị chặn 403 ở /seller, /product/new, /admin/**
        mockMvc.perform(get("/seller").session(loginAs(applicant.getEmail())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/product/new").session(loginAs(applicant.getEmail())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin").session(loginAs(applicant.getEmail())))
                .andExpect(status().isForbidden());

        MockHttpSession applicantSession = loginAs(applicant.getEmail());

        // 2. Validate form đăng ký người bán sai -> trả form kèm lỗi, không lưu DB
        mockMvc.perform(multipart("/seller-register")
                        .file(new MockMultipartFile("productImages", "bad.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8))).with(csrf())
                        .session(applicantSession)
                        .param("sellerFullName", "A")
                        .param("sellerEmail", "khong-hop-le")
                        .param("sellerPhone", "123")
                        .param("sellerAddress", "HCM")
                        .param("storeName", "")
                        .param("storeDescription", "ngan")
                        .param("businessAddress", "")
                        .param("products[0].name", "")
                        .param("products[0].categoryId", String.valueOf(category.getId()))
                        .param("products[0].description", "ngan")
                        .param("products[0].price", "100")
                        .param("products[0].quantity", "0"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/seller-register"))
                .andExpect(model().attributeHasErrors("sellerAppForm"));
        assertTrue(sellerApplicationRepository.findByUserIdOrderByCreatedAtDesc(applicant.getId()).isEmpty());

        // 3. Gửi hồ sơ hợp lệ (2 sản phẩm) -> PENDING
        mockMvc.perform(multipart("/seller-register")
                        .file(validPng("productImages"))
                        .file(validPng("productImages")).with(csrf())
                        .session(applicantSession)
                        .param("sellerFullName", "Nguyễn Văn An")
                        .param("sellerEmail", applicant.getEmail())
                        .param("sellerPhone", "0912345678")
                        .param("sellerAddress", "123 Lê Lợi, Quận 1, TP. Hồ Chí Minh")
                        .param("storeName", "An Tech Official")
                        .param("storeDescription", "Chuyên kinh doanh phụ kiện công nghệ chính hãng và thiết bị thông minh.")
                        .param("businessAddress", "123 Lê Lợi, Quận 1, TP. Hồ Chí Minh")
                        .param("products[0].name", "Chuột không dây Silent Pro")
                        .param("products[0].categoryId", String.valueOf(category.getId()))
                        .param("products[0].description", "Chuột văn phòng pin sạc 3 tháng, kết nối Bluetooth 5.2 ổn định.")
                        .param("products[0].price", "350000")
                        .param("products[0].quantity", "15")
                        .param("products[1].name", "Bàn phím cơ mini 65%")
                        .param("products[1].categoryId", String.valueOf(category.getId()))
                        .param("products[1].description", "Bàn phím cơ switch êm, đèn nền trắng thanh lịch, bảo hành 12 tháng.")
                        .param("products[1].price", "890000")
                        .param("products[1].quantity", "8"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/seller-register"));

        SellerApplication app = sellerApplicationRepository.findFirstByUserIdOrderByCreatedAtDesc(applicant.getId())
                .orElseThrow();
        assertEquals(SellerApplicationStatus.PENDING, app.getStatus());

        // Xóa danh mục đang được sản phẩm trong hồ sơ tham chiếu -> bị chặn
        mockMvc.perform(post("/admin/categories/" + category.getId() + "/delete").with(csrf())
                        .session(loginAs(admin.getEmail())))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));
        assertTrue(categoryRepository.findById(category.getId()).isPresent());

        // Người dùng khác không xem được hồ sơ của An
        mockMvc.perform(get("/seller-register/" + app.getId())
                        .session(loginAs(buyerUser.getEmail())))
                .andExpect(status().isForbidden());

        // 4. Admin từ chối kèm lý do -> người nộp thấy lý do -> chỉnh sửa & gửi lại
        mockMvc.perform(post("/admin/seller-applications/" + app.getId() + "/reject").with(csrf())
                        .param("reason", "Vui lòng bổ sung chi tiết chính sách bảo hành gian hàng.")
                        .session(loginAs(admin.getEmail())))
                .andExpect(status().is3xxRedirection());

        assertEquals(SellerApplicationStatus.REJECTED,
                sellerApplicationRepository.findById(app.getId()).orElseThrow().getStatus());
        mockMvc.perform(get("/seller").session(applicantSession))
                .andExpect(status().isForbidden());

        String existingUrl = sellerApplicationService.getForOwnerOrAdmin(app.getId(), applicant)
                .getProducts().get(0).getImageUrl();
        mockMvc.perform(multipart("/seller-register").with(csrf())
                        .session(applicantSession)
                        .param("sellerFullName", "Nguyễn Văn An")
                        .param("sellerEmail", applicant.getEmail())
                        .param("sellerPhone", "0912345678")
                        .param("sellerAddress", "123 Lê Lợi, Quận 1, TP. Hồ Chí Minh")
                        .param("storeName", "An Tech Official")
                        .param("storeDescription", "Chuyên phụ kiện chính hãng, bảo hành 1 đổi 1 trong 12 tháng toàn quốc.")
                        .param("businessAddress", "123 Lê Lợi, Quận 1, TP. Hồ Chí Minh")
                        .param("products[0].name", "Chuột không dây Silent Pro V2")
                        .param("products[0].categoryId", String.valueOf(category.getId()))
                        .param("products[0].description", "Chuột văn phòng pin sạc 3 tháng, bảo hành 12 tháng chính hãng.")
                        .param("products[0].price", "390000")
                        .param("products[0].quantity", "20")
                        .param("products[0].existingImageUrl", existingUrl))
                .andExpect(status().is3xxRedirection());

        // 5. Admin phê duyệt + kiểm tra tranh chấp xử lý trùng + cấp quyền SELLER ngay trong phiên cũ
        mockMvc.perform(post("/admin/seller-applications/" + app.getId() + "/approve").with(csrf())
                        .session(loginAs(admin.getEmail())))
                .andExpect(status().is3xxRedirection());

        assertEquals(SellerApplicationStatus.APPROVED,
                sellerApplicationRepository.findById(app.getId()).orElseThrow().getStatus());
        assertEquals("CUSTOMER", userRepository.findById(applicant.getId()).orElseThrow().getRole().getName());

        assertThrows(BusinessException.class,
                () -> sellerApplicationService.reject(app.getId(), admin, "Không được ghi đè hồ sơ đã duyệt"));

        mockMvc.perform(get("/seller").session(applicantSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Kênh người bán")));
        mockMvc.perform(get("/product/new").session(applicantSession))
                .andExpect(status().isOk());

        // Hồ sơ bán hàng được duyệt không thu hồi vai trò mua hàng.
        mockMvc.perform(get("/cart").session(applicantSession)).andExpect(status().isOk());

        Product offered = exchangeProduct("Sản phẩm đem đổi", applicant);
        Product wanted = exchangeProduct("Sản phẩm muốn đổi", buyerUser);
        mockMvc.perform(get("/exchange/new/{id}", wanted.getId()).session(applicantSession))
                .andExpect(status().isOk());
        mockMvc.perform(post("/exchange/new").with(csrf()).session(applicantSession)
                        .param("targetProductId", wanted.getId().toString())
                        .param("offeredProductId", offered.getId().toString()))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("/exchange/*"));
        mockMvc.perform(get("/exchange/inbox").session(applicantSession).param("tab", "sent"))
                .andExpect(status().isOk()).andExpect(content().string(containsString(wanted.getName())));

        // 6. Toàn bộ các trang /admin/** mở được & có dữ liệu audit log
        for (String path : List.of("/admin", "/admin/users",
                "/admin/users/" + applicant.getId(), "/admin/stores",
                "/admin/seller-applications", "/admin/seller-applications/" + app.getId(),
                "/admin/categories", "/admin/products", "/admin/orders",
                "/admin/exchanges", "/admin/conversations", "/admin/reviews",
                "/admin/notifications", "/admin/engagement", "/admin/audit-logs")) {
            mockMvc.perform(get(path).session(loginAs(admin.getEmail())))
                    .andExpect(status().isOk());
        }
        assertTrue(adminAuditLogRepository.count() >= 3);
    }

    @Test
    void shoppingCheckout_adminOrderStatusAndCancelStockRestore_workEndToEnd() throws Exception {
        // Cấp quyền SELLER cho applicant bằng luồng duyệt thật
        MockHttpSession sellerSession = loginAs(applicant.getEmail());
        mockMvc.perform(multipart("/seller-register")
                        .file(validPng("productImages")).with(csrf())
                        .session(sellerSession)
                        .param("sellerFullName", "Nguyễn Văn An")
                        .param("sellerEmail", applicant.getEmail())
                        .param("sellerPhone", "0912345678")
                        .param("sellerAddress", "Hà Nội")
                        .param("storeName", "Shop An")
                        .param("storeDescription", "Cửa hàng điện thoại chính hãng uy tín nhiều năm.")
                        .param("businessAddress", "Hà Nội")
                        .param("products[0].name", "iPhone 15")
                        .param("products[0].categoryId", String.valueOf(category.getId()))
                        .param("products[0].description", "Điện thoại mới nguyên hộp bảo hành 12 tháng chính hãng.")
                        .param("products[0].price", "18000000")
                        .param("products[0].quantity", "5"))
                .andExpect(status().is3xxRedirection());

        Long appId = sellerApplicationRepository.findFirstByUserIdOrderByCreatedAtDesc(applicant.getId())
                .orElseThrow().getId();
        mockMvc.perform(post("/admin/seller-applications/" + appId + "/approve").with(csrf())
                        .session(loginAs(admin.getEmail())))
                .andExpect(status().is3xxRedirection());

        // Seller đăng bán sản phẩm
        mockMvc.perform(multipart("/product/new").with(csrf())
                        .session(sellerSession)
                        .param("name", "iPhone 15 Pro Max")
                        .param("description", "Máy chính hãng VN/A, dung lượng 256GB, còn bảo hành dài.")
                        .param("price", "25000000")
                        .param("quantity", "3")
                        .param("categoryId", String.valueOf(category.getId()))
                        .param("condition", "NEW")
                        .param("tradeType", "BOTH")
                        .param("province", "Hà Nội").param("ward", "Phường Ba Đình")
                        .param("imageUrls", "/images/default-product.svg"))
                .andExpect(status().is3xxRedirection());

        Product product = productRepository.findAll().get(0);

        mockMvc.perform(multipart("/product/{id}/edit", product.getId()).with(csrf())
                        .session(sellerSession)
                        .param("name", "iPhone 15 Pro Max")
                        .param("description", "Đã chỉnh sửa mô tả sản phẩm thử nghiệm.")
                        .param("price", "25000000").param("quantity", "3")
                        .param("categoryId", category.getId().toString())
                        .param("condition", "NEW").param("tradeType", "BOTH")
                        .param("province", "Hà Nội").param("ward", "Phường Ba Đình").param("imageUrls", "/images/default-product.svg"))
                .andExpect(status().is3xxRedirection());
        assertEquals("Đã chỉnh sửa mô tả sản phẩm thử nghiệm.",
                productRepository.findById(product.getId()).orElseThrow().getDescription());

        Product disposable = exchangeProduct("Sản phẩm kiểm tra xóa", applicant);
        mockMvc.perform(post("/product/{id}/delete", disposable.getId()).with(csrf()).session(sellerSession))
                .andExpect(status().is3xxRedirection());
        assertFalse(productRepository.existsById(disposable.getId()));

        assertEquals(ProductStatus.PENDING, product.getStatus());
        mockMvc.perform(get("/product/{id}", product.getId())).andExpect(status().isNotFound());
        mockMvc.perform(post("/admin/products/{id}/review", product.getId()).with(csrf())
                        .session(loginAs(admin.getEmail()))
                        .with(csrf())
                        .param("approve", "true"))
                .andExpect(status().is3xxRedirection());
        assertEquals(ProductStatus.AVAILABLE, productRepository.findById(product.getId()).orElseThrow().getStatus());

        // Người mua thêm vào giỏ và thanh toán tại /checkout
        MockHttpSession buyerSession = loginAs(buyerUser.getEmail());
        mockMvc.perform(post("/cart/add").with(csrf())
                        .session(buyerSession)
                        .param("productId", String.valueOf(product.getId()))
                        .param("quantity", "1"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/checkout").session(buyerSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("iPhone 15 Pro Max")));

        mockMvc.perform(post("/checkout").with(csrf())
                        .session(buyerSession)
                        .param("receiverName", "Vũ Thu Hương")
                        .param("receiverPhone", "0967890123")
                        .param("address", "12 Nguyễn Huệ")
                        .param("province", "TP. Hồ Chí Minh").param("ward", "Phường Sài Gòn")
                        .param("shippingMethod", "STANDARD")
                        .param("paymentMethod", "COD"))
                .andExpect(status().is3xxRedirection());

        Order order = orderRepository.findAll().get(0);
        assertEquals(2, productRepository.findById(product.getId()).orElseThrow().getQuantity());

        // Admin xem chi tiết đơn và hủy đơn -> hoàn lại tồn kho và ghi audit log
        mockMvc.perform(get("/admin/orders/" + order.getId())
                        .session(loginAs(admin.getEmail())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(order.getCode())));

        mockMvc.perform(post("/admin/orders/" + order.getId() + "/status").with(csrf())
                        .param("status", "CANCELLED")
                        .session(loginAs(admin.getEmail())))
                .andExpect(status().is3xxRedirection());

        assertEquals(OrderStatus.CANCELLED, orderRepository.findById(order.getId()).orElseThrow().getStatus());
        assertEquals(3, productRepository.findById(product.getId()).orElseThrow().getQuantity());

        mockMvc.perform(post("/admin/products/{id}/delete", product.getId()).with(csrf())
                        .session(loginAs(admin.getEmail())))
                .andExpect(status().is3xxRedirection());
        assertEquals(ProductStatus.HIDDEN, productRepository.findById(product.getId()).orElseThrow().getStatus());
        mockMvc.perform(get("/orders/{id}", order.getId()).session(buyerSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(product.getName())));
    }

    private Product exchangeProduct(String name, User owner) {
        Product product = new Product();
        product.setName(name);
        product.setSeller(owner);
        product.setCategory(category);
        product.setPrice(new java.math.BigDecimal("150000"));
        product.setTradeType(TradeType.BOTH);
        return productRepository.saveAndFlush(product);
    }

    @Test
    void messaging_startReuseSendPollAccessControl_andAdminModeration() throws Exception {
        // Cấp quyền SELLER cho applicant và tạo 1 sản phẩm
        MockHttpSession sellerSession = loginAs(applicant.getEmail());
        mockMvc.perform(multipart("/seller-register")
                        .file(validPng("productImages")).with(csrf())
                        .session(sellerSession)
                        .param("sellerFullName", "Nguyễn Văn An")
                        .param("sellerEmail", applicant.getEmail())
                        .param("sellerPhone", "0912345678")
                        .param("sellerAddress", "Hà Nội")
                        .param("storeName", "Shop An")
                        .param("storeDescription", "Cửa hàng điện thoại chính hãng uy tín nhiều năm.")
                        .param("businessAddress", "Hà Nội")
                        .param("products[0].name", "Tai nghe AirPods")
                        .param("products[0].categoryId", String.valueOf(category.getId()))
                        .param("products[0].description", "Tai nghe chính hãng nguyên seal còn bảo hành Apple.")
                        .param("products[0].price", "3500000")
                        .param("products[0].quantity", "4"))
                .andExpect(status().is3xxRedirection());
        Long appId = sellerApplicationRepository.findFirstByUserIdOrderByCreatedAtDesc(applicant.getId())
                .orElseThrow().getId();
        mockMvc.perform(post("/admin/seller-applications/" + appId + "/approve").with(csrf())
                        .session(loginAs(admin.getEmail())))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(multipart("/product/new").with(csrf())
                        .session(sellerSession)
                        .param("name", "Tai nghe AirPods Pro")
                        .param("description", "Hàng chính hãng fullbox bảo hành 12 tháng toàn quốc.")
                        .param("price", "4900000")
                        .param("quantity", "2")
                        .param("categoryId", String.valueOf(category.getId()))
                        .param("condition", "NEW")
                        .param("tradeType", "SALE")
                        .param("province", "Hà Nội").param("ward", "Phường Ba Đình")
                        .param("imageUrls", "/images/default-product.svg"))
                .andExpect(status().is3xxRedirection());

        Product sellerProduct = productRepository.findAll().get(0);

        mockMvc.perform(post("/admin/products/{id}/review", sellerProduct.getId()).with(csrf())
                        .session(loginAs(admin.getEmail()))
                        .with(csrf())
                        .param("approve", "true"))
                .andExpect(status().is3xxRedirection());

        // Kiểm tra nút "Liên hệ người bán" hiển thị trên trang chi tiết sản phẩm
        mockMvc.perform(get("/product/" + sellerProduct.getId())
                        .session(loginAs(buyerUser.getEmail())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Liên hệ người bán")));

        // Bấm "Liên hệ người bán" tạo hội thoại và tái sử dụng đúng hội thoại đó
        MvcResult firstStart = mockMvc.perform(post("/messages/start").with(csrf())
                        .param("productId", String.valueOf(sellerProduct.getId()))
                        .session(loginAs(buyerUser.getEmail())))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        String redirected = firstStart.getResponse().getRedirectedUrl();
        assertNotNull(redirected);
        Long convId = Long.parseLong(redirected.substring("/messages/".length()));

        mockMvc.perform(post("/messages/start").with(csrf())
                        .param("productId", String.valueOf(sellerProduct.getId()))
                        .session(loginAs(buyerUser.getEmail())))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/messages/" + convId));

        // Outsider (không thuộc hội thoại) bị chặn 403
        User outsider = registerViaHttp("Người Ngoài", "outsider@vietmarket.vn", "0999888777");
        mockMvc.perform(get("/messages/" + convId)
                        .session(loginAs(outsider.getEmail())))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/messages/" + convId + "/send-ajax").with(csrf())
                        .param("content", "Tin nhắn trái phép")
                        .session(loginAs(outsider.getEmail())))
                .andExpect(status().isForbidden());

        // Chặn tin nhắn rỗng
        mockMvc.perform(post("/messages/" + convId + "/send-ajax").with(csrf())
                        .param("content", "   ")
                        .accept(MediaType.APPLICATION_JSON)
                        .session(loginAs(buyerUser.getEmail())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ok").value(false));

        // Gửi tin hợp lệ -> lưu DB -> người bán poll thấy -> Admin kiểm duyệt ẩn tin vi phạm
        String msgText = "Shop ơi AirPods Pro còn bảo hành không ạ?";
        MvcResult sentResult = mockMvc.perform(post("/messages/" + convId + "/send-ajax").with(csrf())
                        .param("content", msgText)
                        .accept(MediaType.APPLICATION_JSON)
                        .session(loginAs(buyerUser.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true))
                .andExpect(jsonPath("$.content").value(msgText))
                .andReturn();

        mockMvc.perform(get("/messages/" + convId + "/poll")
                        .param("afterId", "0")
                        .session(loginAs(applicant.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages[?(@.content == '" + msgText + "')]").exists());

        String bodyJson = sentResult.getResponse().getContentAsString();
        Long msgId = Long.parseLong(bodyJson.replaceAll(".*\"id\"\\s*:\\s*(\\d+).*", "$1"));

        mockMvc.perform(post("/admin/conversations/" + convId + "/messages/" + msgId + "/hide").with(csrf())
                        .session(loginAs(admin.getEmail())))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/admin/conversations/" + convId)
                        .session(loginAs(admin.getEmail())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("[Tin nhắn đã bị quản trị viên ẩn]")));
    }
}
