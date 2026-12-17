package com.vietmarket;

import com.vietmarket.config.BootContextHolder;
import com.vietmarket.entity.*;
import com.vietmarket.repository.*;
import com.vietmarket.service.EmailService;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:catalog_test;MODE=MySQL;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER,ORDER",
        "vietmarket.demo-products.enabled=false",
        "vietmarket.test-accounts.enabled=true",
        "vietmarket.test-accounts.password=CatalogTest2026!"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductCatalogCheckoutTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderDetailRepository orderDetailRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private ProductInformationRepository productInformationRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @MockBean
    private EmailService emailService;

    private User applicant;
    private User buyerUser;
    private Category category;

    @BeforeEach
    void setUp() {
        category = categoryRepository.findAll().getFirst();
        buyerUser = userRepository.findByEmail("customer1@example.com").orElseThrow();
        applicant = userRepository.findByEmail("customer2@example.com").orElseThrow();
    }

    private MockHttpSession loginAs(String email) throws Exception {
        MockHttpSession session = (MockHttpSession) mockMvc.perform(post("/login").with(csrf())
                        .param("email", email).param("password", "CatalogTest2026!"))
                .andExpect(redirectedUrl("/"))
                .andReturn().getRequest().getSession(false);
        assertNotNull(session);
        session.setAttribute(BootContextHolder.SESSION_KEY, BootContextHolder.BOOT_ID);
        return session;
    }

    @Test
    void catalogCheckoutKeepsCartAndUsesRecordedSalesAndReviews() throws Exception {
        Product cartProduct = catalogProduct("Phụ kiện trong giỏ", 100_000);
        Product selected = catalogProduct("Điện thoại mua ngay", 600_000);
        Product option = catalogProduct("Điện thoại bản đen", 650_000);
        ProductVariant variant = new ProductVariant();
        variant.setProduct(selected);
        variant.setItem(option);
        variant.setLabel("Đen");
        productVariantRepository.saveAndFlush(variant);

        transactionTemplate.executeWithoutResult(status -> {
            ProductInformation info = new ProductInformation();
            info.setProduct(productRepository.getReferenceById(selected.getId()));
            info.getSpecifications().put("Màu", "Đen");
            productInformationRepository.saveAndFlush(info);
        });

        MockHttpSession session = loginAs(buyerUser.getEmail());
        mockMvc.perform(get("/products").param("q", "Điện thoại")
                        .param("category", category.getId().toString()).param("maxPrice", "625000"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(selected.getName())))
                .andExpect(content().string(not(containsString(option.getName()))));
        mockMvc.perform(get("/product/{id}", cartProduct.getId()).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đang cập nhật")))
                .andExpect(content().string(not(containsString("id=\"catalog-variant\""))));
        mockMvc.perform(get("/product/{id}", selected.getId()).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Phí vận chuyển dự kiến: 30.000 ₫ mỗi người bán")))
                .andExpect(content().string(containsString("Mua ngay")))
                .andExpect(content().string(containsString("id=\"catalog-variant\"")));

        mockMvc.perform(post("/cart/add").with(csrf()).session(session)
                        .param("productId", cartProduct.getId().toString()).param("quantity", "2"))
                .andExpect(redirectedUrl("/product/" + cartProduct.getId()));
        mockMvc.perform(post("/product/{id}/buy-now", selected.getId()).with(csrf()).session(session)
                        .param("variantId", variant.getId().toString()).param("quantity", "9"))
                .andExpect(redirectedUrl("/product/" + selected.getId()));

        String checkout = mockMvc.perform(post("/product/{id}/buy-now", selected.getId()).with(csrf()).session(session)
                        .param("variantId", variant.getId().toString()).param("quantity", "2"))
                .andExpect(redirectedUrlPattern("/checkout/buy-now/*"))
                .andReturn().getResponse().getRedirectedUrl();
        mockMvc.perform(get(checkout).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(option.getName())))
                .andExpect(content().string(not(containsString(cartProduct.getName()))));
        mockMvc.perform(post(checkout).with(csrf()).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(option.getName())));
        mockMvc.perform(post(checkout).with(csrf()).session(session)
                        .param("receiverName", "Vũ Thu Hương")
                        .param("receiverPhone", "0967890123")
                        .param("province", "Hà Nội").param("ward", "Phường Ba Đình")
                        .param("address", "12 Nguyễn Huệ")
                        .param("paymentMethod", "COD"))
                .andExpect(redirectedUrlPattern("/orders/*"));
        mockMvc.perform(post(checkout).with(csrf()).session(session))
                .andExpect(redirectedUrl("/products"));
        mockMvc.perform(get("/cart").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(cartProduct.getName())))
                .andExpect(content().string(not(containsString(option.getName()))));

        Order order = orderRepository.findAll().getFirst();
        var orderLine = orderDetailRepository.findAll().getFirst();
        assertEquals(option.getId(), orderLine.getProduct().getId());
        assertEquals(2, orderLine.getQuantity());
        assertEquals(3, productRepository.findById(option.getId()).orElseThrow().getQuantity());
        assertEquals(1, orderRepository.count());
        assertEquals(0, new BigDecimal("30000").compareTo(order.getShippingFee()));

        mockMvc.perform(get("/product/{id}", option.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đã bán 0")));
        order.setStatus(OrderStatus.COMPLETED);
        orderRepository.saveAndFlush(order);
        Review review = new Review();
        review.setReviewer(buyerUser);
        review.setSeller(applicant);
        review.setProduct(option);
        review.setOrder(order);
        review.setRating(5);
        review.setComment("Đúng theo mô tả.");
        reviewRepository.saveAndFlush(review);

        mockMvc.perform(get("/products").param("q", option.getName()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("5,0")))
                .andExpect(content().string(containsString("Đã bán 2")));
    }

    @Test
    void customerCanBuyImmediatelyAndNeedsSellerApprovalToList() throws Exception {
        String email = "approval-check@example.com";
        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", "Khách mới đăng ký")
                        .param("email", email).param("phone", "0971234012")
                        .param("password", "CatalogTest2026!").param("confirmPassword", "CatalogTest2026!")
                        .param("province", "Hà Nội"))
                .andExpect(redirectedUrl("/login"));
        User registered = userRepository.findByEmail(email).orElseThrow();
        assertEquals(AccountStatus.APPROVED, registered.getAccountStatus());
        assertFalse(registered.isAdmin());
        assertFalse(registered.isSellingApproved());

        MockHttpSession customer = loginAs(email);
        mockMvc.perform(get("/account/status").session(customer)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Tài khoản đang hoạt động")));
        mockMvc.perform(get("/cart").session(customer)).andExpect(status().isOk());
        mockMvc.perform(get("/seller-register").session(customer)).andExpect(status().isOk());
        mockMvc.perform(get("/product/new").session(customer)).andExpect(status().isForbidden());

        MockHttpSession admin = loginAs("admin@example.com");
        mockMvc.perform(get("/admin/account-requests").session(admin))
                .andExpect(redirectedUrl("/admin/users"));
        mockMvc.perform(post("/admin/account-requests/{id}", registered.getId()).with(csrf()).session(admin)
                        .param("decision", "REJECTED"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/admin/users/{id}/ban", registered.getId()).with(csrf()).session(admin)
                        .with(csrf())
                        .param("banned", "true").param("reason", "Kiểm thử quản trị"))
                .andExpect(redirectedUrl("/admin/users/" + registered.getId()));
        assertEquals(AccountStatus.BANNED, userRepository.findByEmail(email).orElseThrow().getAccountStatus());
        mockMvc.perform(get("/cart").session(customer)).andExpect(redirectedUrl("/login?error=true"));

    }

    @Test
    void passwordResetRequiresAnUnexpiredSingleUseCode() throws Exception {
        User user = userRepository.findByEmail("customer2@example.com").orElseThrow();
        mockMvc.perform(get("/forgot-password"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("autocomplete=\"one-time-code\""))));

        MockHttpSession reset = new MockHttpSession();
        reset.setAttribute(BootContextHolder.SESSION_KEY, BootContextHolder.BOOT_ID);
        mockMvc.perform(post("/forgot-password/request").with(csrf()).session(reset)
                        .param("email", user.getEmail()))
                .andExpect(redirectedUrl("/forgot-password"));
        ArgumentCaptor<String> sentCode = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordResetCode(any(User.class), sentCode.capture());

        mockMvc.perform(get("/forgot-password").session(reset))
                .andExpect(content().string(containsString("autocomplete=\"one-time-code\"")))
                .andExpect(content().string(not(containsString("name=\"email\" type=\"email\""))));
        mockMvc.perform(post("/forgot-password").with(csrf()).session(reset)
                        .param("code", "incorrect-code")
                        .param("newPassword", "NewCatalogPassword2026!")
                        .param("confirmPassword", "NewCatalogPassword2026!"))
                .andExpect(status().isOk());
        assertEquals(user.getPassword(), userRepository.findById(user.getId()).orElseThrow().getPassword());
        mockMvc.perform(post("/forgot-password").with(csrf()).session(reset)
                        .param("email", "customer1@example.com").param("code", sentCode.getValue())
                        .param("newPassword", "NewCatalogPassword2026!")
                        .param("confirmPassword", "NewCatalogPassword2026!"))
                .andExpect(redirectedUrl("/login"));
        mockMvc.perform(post("/forgot-password").with(csrf()).session(reset)
                        .param("code", sentCode.getValue())
                        .param("newPassword", "AnotherCatalogPassword2026!")
                        .param("confirmPassword", "AnotherCatalogPassword2026!"))
                .andExpect(redirectedUrl("/forgot-password"));
        User updated = userRepository.findById(user.getId()).orElseThrow();
        assertNull(updated.getPasswordResetHash());
        updated.setPassword(user.getPassword());
        userRepository.saveAndFlush(updated);
    }

    @Test
    void marketplaceReportsAndPoliciesRespectStaffPermissions() throws Exception {
        Product product = catalogProduct("Sản phẩm kiểm thử báo cáo", 300_000);
        var csrf = csrf();
        MockHttpSession customer = loginAs("customer1@example.com");
        MockHttpSession support = loginAs("support@example.com");
        MockHttpSession admin = loginAs("admin@example.com");
        mockMvc.perform(post("/product/{id}/report", product.getId()).with(csrf()).session(customer)
                        .param("reason", "Yêu cầu kiểm tra thông tin sản phẩm"))
                .andExpect(redirectedUrl("/product/" + product.getId()));
        mockMvc.perform(get("/cs/product-reports").session(support)).andExpect(status().isOk())
                .andExpect(content().string(containsString(product.getName())));
        mockMvc.perform(get("/admin/product-reports").session(customer)).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/product-reports").session(admin)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/support/staff/new").session(admin)).andExpect(status().isOk());
        mockMvc.perform(post("/admin/marketplace-policy").with(csrf()).session(support)
                        .param("salePolicy", "Nội dung mua bán").param("returnPolicy", "Nội dung đổi trả"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/marketplace-policy").with(csrf()).session(admin)
                        .param("salePolicy", "Nội dung mua bán").param("returnPolicy", "Nội dung đổi trả"))
                .andExpect(redirectedUrl("/admin/marketplace-policy"));
        mockMvc.perform(get("/policies")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Nội dung đổi trả")));
    }

    @Test
    void adminExportsAndSettingsRequireAuthorizationAndCsrf() throws Exception {
        MockHttpSession customer = loginAs("customer1@example.com");
        MockHttpSession admin = loginAs("admin@example.com");
        mockMvc.perform(get("/admin/exports/sales.csv").session(customer)).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/exports/sales.csv").session(admin)
                        .param("from", "2026-12-01").param("to", "2026-12-08"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"vietmarket-doanh-thu.csv\""))
                .andExpect(content().string(containsString("2026-12-01,2026-12-08,COMPLETED")));
        mockMvc.perform(get("/admin/exports/support.csv").session(admin))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Số đánh giá")));
        mockMvc.perform(post("/admin/marketplace-settings").session(admin)
                        .param("phone", "1900 1234").param("email", "support@example.com")
                        .param("announcement", "Thông báo thử nghiệm"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/marketplace-settings").session(admin).with(csrf())
                        .param("phone", "1900 1234").param("email", "support@example.com")
                        .param("announcement", "Thông báo thử nghiệm"))
                .andExpect(redirectedUrl("/admin/marketplace-settings"));
        mockMvc.perform(get("/").session(customer))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Thông báo thử nghiệm")));
        mockMvc.perform(post("/cart/add").session(customer).param("productId", "1").param("quantity", "1"))
                .andExpect(status().isForbidden());
    }

    @Autowired
    private FaqRepository faqRepository;

    @Test
    void storefrontHelpSeparatesCustomerAndStaffPages() throws Exception {
        Faq published = new Faq();
        published.setQuestion("Câu hỏi vận chuyển kiểm thử");
        published.setAnswer("Nội dung FAQ công khai");
        faqRepository.saveAndFlush(published);
        Faq proposal = new Faq();
        proposal.setQuestion("Đề xuất vận chuyển nội bộ");
        proposal.setAnswer("Nội dung chưa công bố");
        proposal.setStatus(Faq.STATUS_PROPOSED);
        faqRepository.saveAndFlush(proposal);

        mockMvc.perform(get("/help").param("q", "vận chuyển"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nội dung FAQ công khai")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Nội dung chưa công bố"))));
        for (String email : java.util.List.of("customer1@example.com", "customer2@example.com")) {
            MockHttpSession session = loginAs(email);
            mockMvc.perform(get("/help").session(session)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("Yêu cầu của tôi")))
                    .andExpect(content().string(org.hamcrest.Matchers.not(containsString("href=\"/cs\""))));
            for (String route : java.util.List.of("/cs", "/cs/reports", "/cs/customers", "/admin/exports/support.csv")) {
                mockMvc.perform(get(route).session(session)).andExpect(status().isForbidden());
            }
            mockMvc.perform(get("/support").session(session)).andExpect(status().isOk());
            mockMvc.perform(get("/seller").session(session)).andExpect(status().isForbidden())
                    .andExpect(content().string(containsString("href=\"/help\"")));
        }
        mockMvc.perform(get("/cs/reports").session(loginAs("support@example.com")))
                .andExpect(redirectedUrl("/cs#thong-ke"));
        mockMvc.perform(get("/cs").session(loginAs("admin@example.com"))).andExpect(status().isOk());
    }

    private Product catalogProduct(String name, long price) {
        Product product = new Product();
        product.setName(name);
        product.setDescription("Mô tả do người bán cung cấp.");
        product.setPrice(BigDecimal.valueOf(price));
        product.setQuantity(5);
        product.setSeller(applicant);
        product.setCategory(category);
        product.setProvince("Hà Nội");
        return productRepository.saveAndFlush(product);
    }

}
