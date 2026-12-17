package com.vietmarket.config;

import com.vietmarket.security.CustomUserDetailsService;
import com.vietmarket.security.DynamicRoleRefreshFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Cấu hình bảo mật toàn hệ thống.
 *
 * Nguyên tắc:
 *  - Trang công khai: ai cũng xem được (trang chủ, danh sách, chi tiết sản phẩm...).
 *  - Trang cần đăng nhập: giỏ hàng, đặt hàng, tin nhắn, trao đổi, hồ sơ...
 *  - /admin/** chỉ ADMIN.
 *  - Mật khẩu mã hóa bằng BCrypt (không thể giải ngược).
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final DynamicRoleRefreshFilter dynamicRoleRefreshFilter;

    /**
     * Dùng để phân biệt "đường dẫn có thật nhưng cần đăng nhập" với
     * "đường dẫn không tồn tại" — xem isKnownPath().
     *
     * Khai báo bằng ObjectProvider (lấy ra khi cần) thay vì inject trực tiếp:
     * RequestMappingHandlerMapping do Spring MVC tạo, mà SecurityFilterChain lại
     * được tạo sớm hơn. Inject trực tiếp dễ sinh lỗi vòng lặp khởi tạo.
     */
    private final ObjectProvider<RequestMappingHandlerMapping> handlerMappingProvider;

    /**
     * Đường dẫn này có controller/bộ xử lý nào phục vụ không?
     *
     * true  = có (ví dụ /profile) -> chưa đăng nhập thì chuyển về /login như cũ.
     * false = gõ sai/không tồn tại -> phải trả 404, KHÔNG bắt người dùng đăng nhập.
     *
     * Không xác định được thì trả true để giữ nguyên hành vi an toàn cũ.
     */
    private boolean isKnownPath(HttpServletRequest request) {
        RequestMappingHandlerMapping mapping = handlerMappingProvider.getIfAvailable();
        if (mapping == null) {
            return true;
        }
        try {
            return mapping.getHandler(request) != null;
        } catch (Exception ex) {
            return true;
        }
    }

    /** Bean mã hóa mật khẩu - dùng chung cho đăng ký và đăng nhập. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authenticationProvider(authenticationProvider())
            .authorizeHttpRequests(auth -> auth
                // --- Tài nguyên tĩnh: luôn cho phép ---
                .requestMatchers("/css/**", "/data/wards.json", "/js/**", "/images/**", "/uploads/**", "/favicon.ico").permitAll()
                // --- Đăng bán / sửa / xóa sản phẩm: chỉ CUSTOMER hoặc ADMIN ---
                // Đặt TRƯỚC quy tắc công khai bên dưới, nếu không /product/new
                // sẽ bị khớp bởi /product/** và mở cho cả khách chưa đăng nhập.
                .requestMatchers("/product/new", "/product/*/edit", "/product/*/delete", "/product/*/status")
                    .hasAnyRole("CUSTOMER", "ADMIN")
                // --- Khu vực kênh người bán: chỉ CUSTOMER hoặc ADMIN ---
                .requestMatchers("/seller", "/seller/**").hasAnyRole("CUSTOMER", "ADMIN")
                // --- Đăng ký người bán: người dùng đã đăng nhập ---
                .requestMatchers("/seller-register", "/seller-register/**", "/account/seller-register/**")
                    .authenticated()
                .requestMatchers("/product/*/report").hasRole("CUSTOMER")
                // --- Trang công khai ---
                // /exchange là sàn trao đổi: khách chưa đăng nhập vẫn xem được danh sách tin.
                // Chỉ các thao tác gửi đề nghị / đăng tin mới cần đăng nhập (xử lý ở controller).
                // LƯU Ý: chỉ mở công khai ĐÚNG đường dẫn "/exchange" (danh sách tin).
                // Trước đây khai báo thêm "/exchange/*" nên các trang con như
                // /exchange/inbox, /exchange/{id}, /exchange/new/{id} cũng bị coi là
                // công khai. Khách chưa đăng nhập vào /exchange/inbox sẽ lọt qua
                // Spring Security, rồi controller gọi currentUser.require() và ném
                // IllegalStateException -> lỗi 500. Bỏ "/exchange/*" để các trang con
                // rơi vào quy tắc anyRequest().authenticated() và được chuyển về /login.
                .requestMatchers("/", "/products", "/product/**", "/search", "/policies", "/help", "/information/*",
                                 "/exchange",
                                 "/login", "/register", "/register/google", "/auth/google", "/forgot-password", "/forgot-password/request",
                                 "/error", "/403").permitAll()
                // --- Khu vực chăm sóc khách hàng: CUSTOMER_SERVICE hoặc ADMIN ---
                // Đặt TRƯỚC /admin/** và anyRequest để nhân viên CSKH vào được dashboard,
                // nhưng KHÔNG vào được các chức năng quản trị hệ thống.
                // CỔNG TỰ PHỤC VỤ CỦA KHÁCH HÀNG: người mua và người bán đều dùng được
                // (một tài khoản có thể vừa mua vừa bán). Quyền sở hữu từng yêu cầu /
                // khiếu nại / cuộc trò chuyện được kiểm tra ở tầng service (chống IDOR).
                .requestMatchers("/support", "/support/**").authenticated()
                .requestMatchers("/cart", "/cart/**", "/system/status").permitAll()

                .requestMatchers("/cs", "/cs/**").hasAnyRole("CUSTOMER_SERVICE", "ADMIN")
                // --- Khu vực quản trị: chỉ ADMIN ---
                .requestMatchers("/admin/**").hasRole("ADMIN")
                // --- Còn lại: phải đăng nhập ---
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .defaultSuccessUrl("/", false)
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .exceptionHandling(ex -> ex
                // Chưa đăng nhập mà vào trang cần quyền -> về trang đăng nhập.
                //
                // SỬA LỖI: trước đây MỌI đường dẫn chưa đăng nhập đều bị đẩy về
                // /login — kể cả đường dẫn gõ sai (/khong-ton-tai). Người dùng bấm
                // một link hỏng lại thấy trang đăng nhập, tưởng nhầm là "bị đăng
                // xuất", và trình duyệt không nhận được 404. Nay: chỉ chuyển về
                // /login khi đường dẫn CÓ THẬT nhưng cần quyền; đường dẫn không tồn
                // tại thì trả 404 đúng chuẩn.
                .authenticationEntryPoint((request, response, authException) -> {
                    LogInterceptor.record(request, null, "BLOCKED_LOGIN", 401);
                    String accept = request.getHeader("Accept");
                    String xrw = request.getHeader("X-Requested-With");
                    if ((accept != null && accept.contains("application/json"))
                            || "XMLHttpRequest".equalsIgnoreCase(xrw)) {
                        response.setStatus(401);
                        response.setContentType("application/json;charset=UTF-8");
                        response.getWriter().write("{\"error\":\"Phiên đăng nhập đã hết hạn hoặc cần đăng nhập lại.\"}");
                    } else if (isKnownPath(request)) {
                        response.sendRedirect("/login?required=true");
                    } else {
                        response.sendError(404);
                    }
                })
                // Đã đăng nhập nhưng không đủ quyền -> 403 JSON (nếu AJAX) hoặc trang /403
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    LogInterceptor.record(request, org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication(), "BLOCKED_ROLE_OR_CSRF", 403);
                    String accept = request.getHeader("Accept");
                    String xrw = request.getHeader("X-Requested-With");
                    if ((accept != null && accept.contains("application/json"))
                            || "XMLHttpRequest".equalsIgnoreCase(xrw)) {
                        response.setStatus(403);
                        response.setContentType("application/json;charset=UTF-8");
                        response.getWriter().write("{\"error\":\"Bạn không có quyền truy cập chức năng này.\"}");
                    } else {
                        response.setStatus(403);
                        request.getRequestDispatcher("/403").forward(request, response);
                    }
                })
            )
            .addFilterBefore(dynamicRoleRefreshFilter, AnonymousAuthenticationFilter.class)
            .csrf(org.springframework.security.config.Customizer.withDefaults());

        return http.build();
    }
    @Bean
    org.springframework.boot.web.servlet.FilterRegistrationBean<org.springframework.web.multipart.support.MultipartFilter>
    multipartBeforeSecurity() {
        org.springframework.web.multipart.support.MultipartFilter filter = new org.springframework.web.multipart.support.MultipartFilter() {
            @Override
            protected void doFilterInternal(jakarta.servlet.http.HttpServletRequest request,
                    jakarta.servlet.http.HttpServletResponse response, jakarta.servlet.FilterChain chain)
                    throws jakarta.servlet.ServletException, java.io.IOException {
                try {
                    super.doFilterInternal(request, response, chain);
                } catch (org.springframework.web.multipart.MaxUploadSizeExceededException ex) {
                    response.sendError(413, "Dung lượng tệp vượt giới hạn (10 MB mỗi tệp, 30 MB mỗi yêu cầu).");
                }
            }

            @Override
            protected boolean shouldNotFilter(jakarta.servlet.http.HttpServletRequest request) {
                return request instanceof org.springframework.web.multipart.MultipartHttpServletRequest;
            }
        };
        filter.setMultipartResolverBeanName("multipartResolver");
        var registration = new org.springframework.boot.web.servlet.FilterRegistrationBean<>(filter);
        registration.setOrder(org.springframework.boot.autoconfigure.security.SecurityProperties.DEFAULT_FILTER_ORDER - 1);
        return registration;
    }
}
