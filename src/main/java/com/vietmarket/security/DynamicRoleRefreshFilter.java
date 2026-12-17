package com.vietmarket.security;

import com.vietmarket.config.BootContextHolder;
import com.vietmarket.entity.User;
import com.vietmarket.entity.AccountStatus;
import com.vietmarket.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Validates session boot identity and syncs user roles/enabled state from the database
 * on every request so role grants, locks, deletions, and local restarts take effect immediately.
 */
@Component
@RequiredArgsConstructor
public class DynamicRoleRefreshFilter extends OncePerRequestFilter {

    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            Object bootId = session.getAttribute(BootContextHolder.SESSION_KEY);
            if (!BootContextHolder.BOOT_ID.equals(bootId)) {
                SecurityContextHolder.clearContext();
                try {
                    session.invalidate();
                } catch (IllegalStateException ignored) {
                }
                filterChain.doFilter(request, response);
                return;
            }
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()
                && auth.getName() != null
                && !"anonymousUser".equals(auth.getPrincipal())) {
            Optional<User> dbUserOpt = userRepository.findByEmail(auth.getName());
            if (dbUserOpt.isEmpty() || !dbUserOpt.get().isEnabled()) {
                SecurityContextHolder.clearContext();
                if (session != null) {
                    try {
                        session.invalidate();
                    } catch (IllegalStateException ignored) {
                    }
                }
                filterChain.doFilter(request, response);
                return;
            }

            User dbUser = dbUserOpt.get();
            AccountStatus status = dbUser.getEffectiveAccountStatus();
            if (status == AccountStatus.SUSPENDED || status == AccountStatus.BANNED) {
                SecurityContextHolder.clearContext();
                if (session != null) session.invalidate();
                response.sendRedirect(request.getContextPath() + "/login?error=true");
                return;
            }
            if (status != AccountStatus.APPROVED && !statusRoute(request)) {
                if ("GET".equals(request.getMethod())) {
                    response.sendRedirect(request.getContextPath() + "/account/status");
                } else {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN);
                }
                return;
            }
            String expectedRole = "ROLE_" + dbUser.getRole().getName();
            boolean matches = auth.getAuthorities().size() == 1
                    && auth.getAuthorities().stream().anyMatch(a -> expectedRole.equals(a.getAuthority()));
            if (!matches) {
                Authentication refreshed = new UsernamePasswordAuthenticationToken(
                        auth.getPrincipal(),
                        auth.getCredentials(),
                        List.of(new SimpleGrantedAuthority(expectedRole))
                );
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(refreshed);
                SecurityContextHolder.setContext(context);
                if (session != null) {
                    session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
                }
            }
        }

        filterChain.doFilter(request, response);
    }
    private boolean statusRoute(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return path.equals("/account/status") || path.equals("/logout")
                || path.equals("/error") || path.equals("/403")
                || path.startsWith("/css/") || path.startsWith("/js/") || path.startsWith("/images/");
    }
}
