package com.vietmarket;

import com.vietmarket.config.BootContextHolder;
import com.vietmarket.config.LocalDatabaseResetter;
import com.vietmarket.dto.RegisterForm;
import com.vietmarket.entity.Category;
import com.vietmarket.entity.AccountStatus;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.entity.SystemState;
import com.vietmarket.entity.User;
import com.vietmarket.repository.*;
import com.vietmarket.service.CategoryService;
import com.vietmarket.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LocalResetAndRegistrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LocalDatabaseResetter localDatabaseResetter;

    @Autowired
    private UserService userService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SystemStateRepository systemStateRepository;

    @Autowired
    private AdminAuditLogRepository adminAuditLogRepository;

    @BeforeEach
    void resetClean() {
        localDatabaseResetter.resetDatabaseAndSeedMinimal(false);
    }

    private RegisterForm form(String name, String email, String phone) {
        RegisterForm f = new RegisterForm();
        f.setFullName(name);
        f.setEmail(email);
        f.setPhone(phone);
        f.setPassword("MatKhau@123");
        f.setConfirmPassword("MatKhau@123");
        f.setProvince("Hà Nội");
        return f;
    }

    @Test
    void googleRegistrationPersistsActiveCustomerAndCannotLinkByExistingEmailAlone() {
        userService.registerGoogle(form("Nguyễn Khách", "google-new@vm.vn", "0916000011"), "google-test-new");
        User registered = userRepository.findByGoogleSubject("google-test-new").orElseThrow();
        assertEquals("CUSTOMER", registered.getRole().getName());
        assertEquals(AccountStatus.APPROVED, registered.getEffectiveAccountStatus());
        assertThrows(BusinessException.class, () -> userService.registerGoogle(
                form("Nguyễn Khách", "other@vm.vn", "0916000012"), "google-test-new"));

        User existing = userService.register(form("Trần Khách", "existing@vm.vn", "0916000013"));
        assertThrows(BusinessException.class, () -> userService.registerGoogle(
                form("Trần Khách", "existing@vm.vn", "0916000014"), "google-test-link"));
        assertNull(userRepository.findById(existing.getId()).orElseThrow().getGoogleSubject());
        assertThrows(BusinessException.class, () -> userService.linkGoogle(existing.getId(), "unrelated@vm.vn", "google-test-link"));

        userService.linkGoogle(existing.getId(), "existing@vm.vn", "google-test-link");
        User linked = userRepository.findByGoogleSubject("google-test-link").orElseThrow();
        assertEquals(existing.getId(), linked.getId());
        assertEquals(AccountStatus.APPROVED, linked.getEffectiveAccountStatus());
        assertEquals("CUSTOMER", linked.getRole().getName());
    }

    @Test
    void localReset_clearsAllData_keepsMinimalRoles_andRefusesNonMysqlLocalWhenEnforced() throws Exception {
        // Tạo dữ liệu rồi reset
        User admin = userService.register(form("Admin Đầu", "first@vm.vn", "0901000001"));
        assertEquals("CUSTOMER", admin.getRole().getName());
        Category cat = categoryService.create("Điện tử", "bi-phone");
        assertNotNull(cat.getId());
        assertEquals(1, userRepository.count());
        assertEquals(1, categoryRepository.count());

        // Kiểm tra guard fail-fast khi bắt buộc MySQL local (đang chạy H2 trong test)
        assertThrows(IllegalStateException.class,
                () -> localDatabaseResetter.resetDatabaseAndSeedMinimal(true));

        // Reset sạch giống lúc khởi động local
        localDatabaseResetter.resetDatabaseAndSeedMinimal(false);

        assertEquals(0, userRepository.count());
        assertEquals(0, categoryRepository.count());
        assertEquals(0, adminAuditLogRepository.count());
        assertEquals(3, roleRepository.count());
        assertTrue(roleRepository.findByName("ADMIN").isPresent());
        assertTrue(roleRepository.findByName("CUSTOMER").isPresent());
        assertEquals("false", systemStateRepository.findById(SystemState.KEY_FIRST_ADMIN_ASSIGNED)
                .orElseThrow().getStateValue());

        // Trang công khai hiển thị sạch sẽ khi database trống
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("VIETMARKET")));
        mockMvc.perform(get("/products"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/exchange"))
                .andExpect(status().isOk());
    }

    @Test
    void publicRegistrationNeverGrantsAdmin() throws Exception {
        // Lượt đăng ký đầu tiên thất bại (validation) -> vẫn chưa gán ADMIN
        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", "A")
                        .param("email", "sai-email")
                        .param("phone", "123")
                        .param("password", "123")
                        .param("confirmPassword", "456"))
                .andExpect(status().isOk());
        assertEquals(0, userRepository.count());
        assertEquals("false", systemStateRepository.findById(SystemState.KEY_FIRST_ADMIN_ASSIGNED)
                .orElseThrow().getStateValue());

        // Tài khoản đăng ký đầu tiên hoạt động với quyền khách hàng
        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", "Quản trị viên Đầu Tiên")
                        .param("email", "admin1@vietmarket.vn")
                        .param("phone", "0911111111")
                        .param("password", "MatKhau@123")
                        .param("confirmPassword", "MatKhau@123")
                        .param("province", "Hà Nội"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        User first = userRepository.findByEmail("admin1@vietmarket.vn").orElseThrow();
        assertEquals("CUSTOMER", first.getRole().getName());
        assertEquals(AccountStatus.APPROVED, first.getAccountStatus());
        assertEquals("false", systemStateRepository.findById(SystemState.KEY_FIRST_ADMIN_ASSIGNED)
                .orElseThrow().getStateValue());

        // Lượt đăng ký thứ hai vẫn nhận quyền khách hàng
        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", "Người dùng Hai")
                        .param("email", "user2@vietmarket.vn")
                        .param("phone", "0922222222")
                        .param("password", "MatKhau@123")
                        .param("confirmPassword", "MatKhau@123")
                        .param("province", "Đà Nẵng"))
                .andExpect(status().is3xxRedirection());
        assertEquals("CUSTOMER", userRepository.findByEmail("user2@vietmarket.vn").orElseThrow().getRole().getName());

        // Xóa tài khoản đầu tiên rồi kiểm tra tài khoản đăng ký tiếp theo
        userRepository.deleteById(first.getId());
        mockMvc.perform(post("/register").with(csrf())
                        .param("fullName", "Người dùng Ba")
                        .param("email", "user3@vietmarket.vn")
                        .param("phone", "0933333333")
                        .param("password", "MatKhau@123")
                        .param("confirmPassword", "MatKhau@123")
                        .param("province", "TP. Hồ Chí Minh"))
                .andExpect(status().is3xxRedirection());
        assertEquals("CUSTOMER", userRepository.findByEmail("user3@vietmarket.vn").orElseThrow().getRole().getName());
    }

    @Test
    void concurrentFirstRegistrationsKeepAllCustomersActive() throws Exception {
        int threads = 5;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<User>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final int idx = i;
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await(5, TimeUnit.SECONDS);
                return userService.register(form(
                        "User " + idx,
                        "concurrent" + idx + "@vietmarket.vn",
                        "098000000" + idx
                ));
            }));
        }

        assertTrue(ready.await(5, TimeUnit.SECONDS));
        go.countDown();

        int adminCount = 0;
        int userCount = 0;
        for (Future<User> f : futures) {
            User u = f.get(10, TimeUnit.SECONDS);
            assertEquals(AccountStatus.APPROVED, u.getAccountStatus());
            if ("ADMIN".equals(u.getRole().getName())) {
                adminCount++;
            } else if ("CUSTOMER".equals(u.getRole().getName())) {
                userCount++;
            }
        }
        pool.shutdown();

        assertEquals(0, adminCount);
        assertEquals(threads, userCount);
    }

    @Test
    void startupActivatesOnlyEnabledPendingCustomers() {
        User waiting = userService.register(form("Khách chờ", "waiting@vm.vn", "0916000021"));
        waiting.setAccountStatus(AccountStatus.PENDING);
        User locked = userService.register(form("Khách bị khóa", "locked@vm.vn", "0916000022"));
        locked.setAccountStatus(AccountStatus.PENDING);
        locked.setEnabled(false);
        User rejected = userService.register(form("Khách bị từ chối", "rejected@vm.vn", "0916000023"));
        rejected.setAccountStatus(AccountStatus.REJECTED);
        User admin = userService.register(form("Quản trị", "admin@vm.vn", "0916000024"));
        admin.setRole(roleRepository.findByName("ADMIN").orElseThrow());
        admin.setAccountStatus(AccountStatus.PENDING);
        userRepository.saveAllAndFlush(List.of(waiting, locked, rejected, admin));

        localDatabaseResetter.onStartup();
        localDatabaseResetter.onStartup();

        User activated = userRepository.findById(waiting.getId()).orElseThrow();
        assertEquals(AccountStatus.APPROVED, activated.getAccountStatus());
        assertEquals("CUSTOMER", activated.getRole().getName());
        assertFalse(activated.isSellingApproved());
        assertFalse(userRepository.findById(locked.getId()).orElseThrow().isEnabled());
        assertEquals(AccountStatus.PENDING, userRepository.findById(locked.getId()).orElseThrow().getAccountStatus());
        assertEquals(AccountStatus.REJECTED, userRepository.findById(rejected.getId()).orElseThrow().getAccountStatus());
        assertEquals(AccountStatus.PENDING, userRepository.findById(admin.getId()).orElseThrow().getAccountStatus());
    }

    @Test
    void staleBootSession_andDisabledUser_areInvalidatedImmediately() throws Exception {
        userService.register(form("Admin", "admin@vm.vn", "0910000001"));
        User u = userService.register(form("User", "buyer@vm.vn", "0910000002"));
        u.setAccountStatus(com.vietmarket.entity.AccountStatus.APPROVED);
        userRepository.saveAndFlush(u);

        MockHttpSession session = (MockHttpSession) mockMvc.perform(post("/login").with(csrf())
                        .param("email", "buyer@vm.vn")
                        .param("password", "MatKhau@123"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getRequest().getSession(false);
        assertNotNull(session);
        session.setAttribute(BootContextHolder.SESSION_KEY, BootContextHolder.BOOT_ID);

        mockMvc.perform(get("/profile").session(session))
                .andExpect(status().isOk());

        // Mô phỏng cookie session từ lần khởi động trước -> phải bị hủy phiên và đẩy về /login
        session.setAttribute(BootContextHolder.SESSION_KEY, "stale-previous-boot-id");
        mockMvc.perform(get("/profile").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?required=true"));

        // Đăng nhập lại rồi khóa tài khoản -> yêu cầu tiếp theo bị chặn khỏi phiên
        MockHttpSession session2 = (MockHttpSession) mockMvc.perform(post("/login").with(csrf())
                        .param("email", "buyer@vm.vn")
                        .param("password", "MatKhau@123"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getRequest().getSession(false);
        assertNotNull(session2);
        session2.setAttribute(BootContextHolder.SESSION_KEY, BootContextHolder.BOOT_ID);

        u.setEnabled(false);
        userRepository.save(u);

        mockMvc.perform(get("/profile").session(session2))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?required=true"));
    }
}

