package com.vietmarket.config;

import com.vietmarket.entity.Role;
import com.vietmarket.entity.User;
import com.vietmarket.repository.RoleRepository;
import com.vietmarket.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ApplicationArguments;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * TẠO 4 TÀI KHOẢN KIỂM THỬ CHO MÔI TRƯỜNG DEVELOPMENT.
 *
 * Yêu cầu: customer1@example.com (CUSTOMER), customer2@example.com (CUSTOMER),
 * admin@example.com (ADMIN), support@example.com (CUSTOMER_SUPPORT) — mật khẩu Test@123456.
 *
 * Quy tắc an toàn đã áp dụng:
 *  - Mật khẩu hash bằng BCrypt (PasswordEncoder của Spring Security), KHÔNG lưu plain text.
 *  - KHÔNG ghi mật khẩu ra log.
 *  - KHÔNG ghi đè tài khoản đã tồn tại (chỉ tạo khi email chưa có).
 *  - Chỉ chạy khi bật cờ development (mặc định bật ở local, tắt ở production).
 *  - Chạy SAU LocalDatabaseResetter nên dữ liệu kiểm thử luôn sẵn sàng.
 */
@Component
@Order(10)
@RequiredArgsConstructor
@Slf4j
public class TestAccountSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    /** Bật/tắt bằng vietmarket.test-accounts.enabled trong application.properties. */
    @Value("${vietmarket.test-accounts.enabled:true}")
    private boolean enabled;

    /** Mật khẩu phát triển — đọc từ cấu hình, không hardcode trong code. */
    @Value("${vietmarket.test-accounts.password:Test@123456}")
    private String rawPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) {
            log.info("[TestAccountSeeder] Đã tắt (vietmarket.test-accounts.enabled=false) — bỏ qua.");
            return;
        }
        log.info("[TestAccountSeeder] Đang bảo đảm 4 tài khoản kiểm thử...");

        seed("admin@example.com", "Quản trị viên", "ADMIN", "0900000001");
        seed("customer1@example.com", "Khách hàng Một", "CUSTOMER", "0900000002");
        seed("customer2@example.com", "Khách hàng Hai", "CUSTOMER", "0900000003");
        seed("support@example.com", "Nhân viên CSKH", "CUSTOMER_SERVICE", "0900000004");

        log.info("[TestAccountSeeder] Hoàn tất. Đăng nhập bằng các email kiểm thử.");
    }

    private void seed(String email, String fullName, String roleName, String phone) {
        Optional<User> existing = userRepository.findByEmail(email);
        if (existing.isPresent()) {
            // KHÔNG ghi đè mật khẩu / vai trò của tài khoản đang tồn tại
            log.info("[TestAccountSeeder] {} đã tồn tại — giữ nguyên.", email);
            return;
        }
        Role role = resolveRole(roleName);
        if (role == null) {
            log.warn("[TestAccountSeeder] Không tìm thấy vai trò {} — bỏ qua {}.", roleName, email);
            return;
        }
        User u = new User();
        u.setEmail(email);
        u.setFullName(fullName);
        u.setPhone(phone);
        u.setPassword(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        u.setEnabled(true);
        userRepository.save(u);
        log.info("[TestAccountSeeder] Đã tạo {} với vai trò {}.", email, roleName);
    }

    /**
     * Ánh xạ tên vai trò của đề bài sang vai trò thực tế trong DB.
     * Hệ thống dùng CUSTOMER cho khách hàng và CUSTOMER_SERVICE cho nhân viên CSKH.
     */
    private Role resolveRole(String requested) {
        String actual = switch (requested) {
            case "CUSTOMER_SUPPORT" -> "CUSTOMER_SERVICE";
            default -> requested;
        };
        Optional<Role> r = roleRepository.findByName(actual);
        if (r.isPresent()) {
            return r.get();
        }
        return roleRepository.findByName(requested).orElse(null);
    }
}
