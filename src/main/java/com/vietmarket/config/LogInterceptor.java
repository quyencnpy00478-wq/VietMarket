package com.vietmarket.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import java.time.Instant;

/** Request audit, no query strings, passwords or request bodies. */
public class LogInterceptor implements HandlerInterceptor {
    private static final Logger LOG = LoggerFactory.getLogger(LogInterceptor.class);
    public static void record(HttpServletRequest request, Authentication auth, String result, int status) {
        request.setAttribute("vm.audit.logged", true);
        LOG.info("time={} method={} url={} user={} roles={} result={} status={}", Instant.now(),
                request.getMethod(), clean(request.getRequestURI()), auth == null ? "guest" : clean(auth.getName()),
                auth == null ? "[]" : auth.getAuthorities(), result, status);
    }
    private static String clean(String s) { return s == null ? "" : s.replaceAll("[\\r\\n]", "_"); }
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        if (request.getAttribute("vm.audit.logged") == null) {
            int status = response.getStatus();
            record(request, SecurityContextHolder.getContext().getAuthentication(),
                    status == 401 || status == 403 ? "BLOCKED" : status >= 400 || ex != null ? "ERROR" : "ALLOWED", status);
        }
    }
}
