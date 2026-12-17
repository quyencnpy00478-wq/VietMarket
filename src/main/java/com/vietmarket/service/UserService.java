package com.vietmarket.service;

import com.vietmarket.dto.ProfileForm;
import com.vietmarket.dto.RegisterForm;
import com.vietmarket.entity.Role;
import com.vietmarket.entity.AccountStatus;
import com.vietmarket.entity.User;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.RoleRepository;
import com.vietmarket.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Nghiệp vụ tài khoản: đăng ký, đổi mật khẩu, cập nhật hồ sơ, khóa/mở khóa.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    /** Đăng ký tài khoản khách hàng có thể đăng nhập ngay. */
    @Transactional
    public User register(RegisterForm form) {
        return createAccount(form, "CUSTOMER");
    }

    @Transactional
    public void registerGoogle(RegisterForm form, String subject) {
        registerGoogle(form, subject, null);
    }

    @Transactional
    public void registerGoogle(RegisterForm form, String subject, String avatarUrl) {
        if (userRepository.findByGoogleSubject(subject).isPresent()) {
            throw new BusinessException("Tài khoản Google này đã được liên kết.");
        }
        User created = createAccount(form, "CUSTOMER");
        created.setGoogleSubject(subject);
        if (avatarUrl != null && !avatarUrl.isBlank() && avatarUrl.length() <= 255) {
            created.setAvatar(avatarUrl);
        }
        userRepository.flush();
    }

    @Transactional
    public void linkGoogle(Long accountId, String email, String subject) {
        linkGoogle(accountId, email, subject, null);
    }

    @Transactional
    public void linkGoogle(Long accountId, String email, String subject, String avatarUrl) {
        User account = userRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản"));
        if (!account.isEnabled() || account.getEffectiveAccountStatus() != AccountStatus.APPROVED
                || !account.getEmail().equalsIgnoreCase(email)) {
            throw new BusinessException("Email Google phải trùng email của tài khoản VietMarket đang hoạt động.");
        }
        if (account.getGoogleSubject() != null && !account.getGoogleSubject().equals(subject)) {
            throw new BusinessException("Tài khoản VietMarket đã liên kết với một tài khoản Google khác.");
        }
        if (userRepository.findByGoogleSubject(subject).filter(user -> !user.getId().equals(accountId)).isPresent()) {
            throw new BusinessException("Tài khoản Google này đã được liên kết.");
        }
        account.setGoogleSubject(subject);
        if ((account.getAvatar() == null || account.getAvatar().isBlank())
                && avatarUrl != null && !avatarUrl.isBlank() && avatarUrl.length() <= 255) {
            account.setAvatar(avatarUrl);
        }
        userRepository.flush();
    }

    @Transactional
    public User createSupportAccount(RegisterForm form, User admin) {
        if (!admin.isAdmin()) {
            throw new com.vietmarket.exception.ForbiddenException("Chỉ Admin được tạo tài khoản CSKH.");
        }
        return createAccount(form, "CUSTOMER_SERVICE");
    }

    private User createAccount(RegisterForm form, String roleName) {
        if (!form.isPasswordConfirmed()) {
            throw new BusinessException("Mật khẩu xác nhận không khớp");
        }
        String email = form.getEmail().trim().toLowerCase(Locale.ROOT);
        String phone = form.getPhone().trim();

        if (userRepository.existsByEmail(email)) {
            throw new BusinessException("Email này đã được đăng ký. Vui lòng dùng email khác hoặc đăng nhập.");
        }
        if (userRepository.existsByPhone(phone)) {
            throw new BusinessException("Số điện thoại này đã được đăng ký.");
        }

        Role assignedRole = roleRepository.findByName(roleName)
                .orElseThrow(() -> new NotFoundException("Chưa có vai trò khách hàng trong hệ thống"));

        User user = new User();
        user.setFullName(form.getFullName().trim());
        user.setEmail(email);
        user.setPhone(phone);
        user.setPassword(passwordEncoder.encode(form.getPassword()));
        user.setProvince(form.getProvince());
        user.setRole(assignedRole);
        user.setEnabled(true);
        user.setAccountStatus(AccountStatus.APPROVED);
        return userRepository.saveAndFlush(user);
    }

    public User findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản"));
    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng"));
    }

    @Transactional
    public void requestPasswordReset(String email) {
        emailService.requirePasswordResetDelivery();
        userRepository.findForPasswordReset(email.strip().toLowerCase(Locale.ROOT))
                .filter(User::isEnabled)
                .ifPresent(user -> {
                    LocalDateTime now = LocalDateTime.now();
                    if (user.getPasswordResetExpires() != null
                            && user.getPasswordResetExpires().isAfter(now.plusMinutes(14))) return;
                    String code = UUID.randomUUID().toString();
                    user.setPasswordResetHash(resetHash(code));
                    user.setPasswordResetExpires(now.plusMinutes(15));
                    emailService.sendPasswordResetCode(user, code);
                });
    }

    @Transactional
    public void resetPassword(String email, String code, String newPassword) {
        User user = userRepository.findForPasswordReset(email.strip().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new BusinessException("Mã xác nhận không hợp lệ hoặc đã hết hạn."));
        String expected = user.getPasswordResetHash();
        if (!user.isEnabled() || expected == null || user.getPasswordResetExpires() == null
                || !user.getPasswordResetExpires().isAfter(LocalDateTime.now())
                || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
                        resetHash(code.strip()).getBytes(StandardCharsets.US_ASCII))) {
            throw new BusinessException("Mã xác nhận không hợp lệ hoặc đã hết hạn.");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setPasswordResetHash(null);
        user.setPasswordResetExpires(null);
    }

    private String resetHash(String code) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(code.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 không khả dụng", ex);
        }
    }

    /** Cập nhật hồ sơ cá nhân; nếu có mật khẩu mới thì đổi luôn. */
    @Transactional
    public User updateProfile(Long userId, ProfileForm form) {
        User user = findById(userId);

        String newEmail = form.getEmail().trim().toLowerCase(Locale.ROOT);
        if (!newEmail.equals(user.getEmail()) && userRepository.existsByEmail(newEmail)) {
            throw new BusinessException("Email này đã được người khác sử dụng");
        }
        String newPhone = form.getPhone().trim();
        if (!newPhone.equals(user.getPhone()) && userRepository.existsByPhone(newPhone)) {
            throw new BusinessException("Số điện thoại này đã được người khác sử dụng");
        }

        user.setFullName(form.getFullName().trim());
        user.setEmail(newEmail);
        user.setPhone(newPhone);
        user.setProvince(form.getProvince());
        user.setBio(form.getBio() == null || form.getBio().isBlank() ? null : form.getBio().trim());

        if (form.getNewPassword() != null && !form.getNewPassword().isBlank()) {
            if (form.getNewPassword().length() < 8) {
                throw new BusinessException("Mật khẩu mới phải có ít nhất 8 ký tự");
            }
            if (!form.getNewPassword().equals(form.getConfirmPassword())) {
                throw new BusinessException("Mật khẩu xác nhận không khớp");
            }
            user.setPassword(passwordEncoder.encode(form.getNewPassword()));
        }
        return userRepository.save(user);
    }

    /**
     * Cập nhật thông tin cửa hàng (tên, điện thoại, tỉnh/thành, mô tả).
     * Kiểm tra trùng số điện thoại với người dùng khác trước khi lưu.
     */
    @Transactional
    public User updateStore(Long userId, String fullName, String phone, String province, String bio) {
        User user = findById(userId);

        if (fullName == null || fullName.trim().length() < 2) {
            throw new BusinessException("Tên cửa hàng phải có ít nhất 2 ký tự");
        }
        if (fullName.trim().length() > 100) {
            throw new BusinessException("Tên cửa hàng tối đa 100 ký tự");
        }
        String newPhone = phone == null ? "" : phone.trim();
        if (!newPhone.matches("^(0|\\+84)[0-9]{9,10}$")) {
            throw new BusinessException("Số điện thoại không hợp lệ (ví dụ: 0912345678)");
        }
        if (!newPhone.equals(user.getPhone()) && userRepository.existsByPhone(newPhone)) {
            throw new BusinessException("Số điện thoại này đã được người khác sử dụng");
        }
        if (bio != null && bio.length() > 1000) {
            throw new BusinessException("Mô tả cửa hàng tối đa 1000 ký tự");
        }

        user.setFullName(fullName.trim());
        user.setPhone(newPhone);
        user.setProvince(province == null || province.isBlank() ? null : province.trim());
        user.setBio(bio == null || bio.isBlank() ? null : bio.trim());
        return userRepository.save(user);
    }

    @Transactional
    public void updateAvatar(Long userId, String avatarUrl) {
        User user = findById(userId);
        user.setAvatar(avatarUrl);
        userRepository.save(user);
    }

    /**
     * Đổi mật khẩu: bắt buộc nhập đúng mật khẩu hiện tại, mật khẩu mới >= 8 ký tự
     * và phải khớp với ô xác nhận.
     */
    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword, String confirmPassword) {
        User user = findById(userId);
        if (currentPassword == null || currentPassword.isBlank()) {
            throw new BusinessException("Vui lòng nhập mật khẩu hiện tại");
        }
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new BusinessException("Mật khẩu hiện tại không đúng");
        }
        if (newPassword == null || newPassword.length() < 8) {
            throw new BusinessException("Mật khẩu mới phải có ít nhất 8 ký tự");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new BusinessException("Mật khẩu xác nhận không khớp");
        }
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new BusinessException("Mật khẩu mới phải khác mật khẩu hiện tại");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    /** Admin khóa / mở khóa tài khoản. Không cho tự khóa chính mình hoặc khóa Admin. */
    @Transactional
    public User toggleEnabled(Long userId, Long adminId) {
        if (userId.equals(adminId)) {
            throw new BusinessException("Bạn không thể tự khóa tài khoản của mình");
        }
        User user = findById(userId);
        if (user.isAdmin()) {
            throw new BusinessException("Không thể khóa tài khoản quản trị viên");
        }
        if (user.getAccountStatus() == AccountStatus.BANNED) {
            throw new BusinessException("Hãy gỡ lệnh cấm trước khi thay đổi khóa tài khoản.");
        }
        user.setEnabled(!user.isEnabled());
        return userRepository.save(user);
    }

    /**
     * Admin CẤP quyền nhân viên chăm sóc khách hàng (CUSTOMER_SERVICE).
     * Đây là cơ chế "chỉ được truy cập các chức năng được Admin cấp quyền":
     * tài khoản thường không tự vào được /cs/** cho tới khi Admin cấp role này.
     */
    @Transactional
    public User grantCustomerServiceRole(Long userId, Long adminId) {
        if (userId.equals(adminId)) {
            throw new BusinessException("Không thể tự cấp quyền cho chính mình");
        }
        User user = findById(userId);
        if (user.isAdmin()) {
            throw new BusinessException("Tài khoản này đã là quản trị viên, không cần cấp quyền CSKH");
        }
        if (user.getRole() != null && "CUSTOMER_SERVICE".equals(user.getRole().getName())) {
            throw new BusinessException("Tài khoản này đã là nhân viên chăm sóc khách hàng");
        }
        Role csRole = roleRepository.findByName("CUSTOMER_SERVICE")
                .orElseThrow(() -> new NotFoundException("Chưa có vai trò CUSTOMER_SERVICE trong hệ thống"));
        user.setRole(csRole);
        return userRepository.save(user);
    }

    /** Admin THU HỒI quyền CSKH (hạ về CUSTOMER). */
    @Transactional
    public User revokeCustomerServiceRole(Long userId, Long adminId) {
        if (userId.equals(adminId)) {
            throw new BusinessException("Không thể thay đổi vai trò của chính mình");
        }
        User user = findById(userId);
        if (user.isAdmin()) {
            throw new BusinessException("Không thể hạ quyền quản trị viên");
        }
        if (user.getRole() == null || !"CUSTOMER_SERVICE".equals(user.getRole().getName())) {
            throw new BusinessException("Tài khoản này hiện không phải nhân viên chăm sóc khách hàng");
        }
        Role userRole = roleRepository.findByName("CUSTOMER")
                .orElseThrow(() -> new NotFoundException("Chưa có vai trò CUSTOMER trong hệ thống"));
        user.setRole(userRole);
        return userRepository.save(user);
    }

    /** Admin cập nhật thông tin gian hàng của người bán. */
    @Transactional
    public User adminUpdateStoreDetails(Long userId, String storeName, String businessAddress) {
        User user = findById(userId);
        String cleanStore = storeName == null ? "" : storeName.trim();
        String cleanAddr = businessAddress == null ? "" : businessAddress.trim();
        if (cleanStore.length() < 2 || cleanStore.length() > 120) {
            throw new BusinessException("Tên gian hàng phải từ 2 đến 120 ký tự");
        }
        if (cleanAddr.length() > 255) {
            throw new BusinessException("Địa chỉ kinh doanh tối đa 255 ký tự");
        }
        user.setStoreName(cleanStore);
        user.setBusinessAddress(cleanAddr.isEmpty() ? null : cleanAddr);
        return userRepository.save(user);
    }

    public List<User> findAll() {
        return userRepository.findAll();
    }

    public long countAll() {
        return userRepository.count();
    }
}
