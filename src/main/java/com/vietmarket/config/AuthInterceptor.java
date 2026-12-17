package com.vietmarket.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;

/** Central MVC role checks. Spring Security still handles authentication and CSRF. */
public class AuthInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean signedIn = auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
        boolean cart = group(path, "/cart");
        if (!signedIn && !cart) {
            LogInterceptor.record(request, auth, "BLOCKED_LOGIN", 302);
            response.sendRedirect(request.getContextPath() + "/login?required=true");
            return false;
        }
        boolean admin = role(auth, "ADMIN"), customer = role(auth, "CUSTOMER"), support = role(auth, "CUSTOMER_SERVICE");
        boolean allowed = group(path, "/admin") ? admin : group(path, "/cs") ? admin || support
                : group(path, "/seller") ? admin || customer : cart ? !signedIn || customer : signedIn;
        if (!allowed) {
            LogInterceptor.record(request, auth, "BLOCKED_ROLE", 403);
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.getRequestDispatcher("/403").forward(request, response);
            return false;
        }
        return true;
    }
    private boolean group(String path, String root) { return path.equals(root) || path.startsWith(root + "/"); }
    private boolean role(Authentication auth, String role) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }
}
