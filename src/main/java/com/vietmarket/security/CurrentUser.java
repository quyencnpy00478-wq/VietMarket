package com.vietmarket.security;

import com.vietmarket.entity.User;
import com.vietmarket.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Tiện ích lấy người dùng đang đăng nhập từ SecurityContext.
 * Dùng trong controller/service để biết "ai đang thao tác".
 */
@Component
@RequiredArgsConstructor
public class CurrentUser {

    private final UserRepository userRepository;

    /** Trả về User đang đăng nhập, hoặc null nếu là khách. */
    public User get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        String email = auth.getName();
        if (email == null || "anonymousUser".equals(email)) {
            return null;
        }
        return userRepository.findByEmail(email).orElse(null);
    }

    /** Bắt buộc phải đăng nhập, ném lỗi nếu không (dùng trong service). */
    public User require() {
        return Optional.ofNullable(get())
                .orElseThrow(() -> new IllegalStateException("Bạn cần đăng nhập để thực hiện thao tác này"));
    }

    public Long getId() {
        User u = get();
        return u == null ? null : u.getId();
    }

    public boolean isLoggedIn() {
        return get() != null;
    }
}
