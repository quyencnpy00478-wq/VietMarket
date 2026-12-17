package com.vietmarket;

import com.vietmarket.config.AuthInterceptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class AuthInterceptorTest {
    private final AuthInterceptor interceptor = new AuthInterceptor();
    @AfterEach void clearContext() { SecurityContextHolder.clearContext(); }
    private void role(String role) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "test@example.com", "", List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }
    @Test void guestCanUseCart() throws Exception {
        assertTrue(interceptor.preHandle(new MockHttpServletRequest("GET", "/cart"), new MockHttpServletResponse(), new Object()));
    }
    @Test void guestCannotCheckout() throws Exception {
        var response = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(new MockHttpServletRequest("GET", "/checkout"), response, new Object()));
        assertEquals("/login?required=true", response.getRedirectedUrl());
    }
    @Test void customerCannotAccessReports() throws Exception {
        role("CUSTOMER"); var response = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(new MockHttpServletRequest("GET", "/admin/report"), response, new Object()));
        assertEquals(403, response.getStatus());
    }
    @Test void adminCanAccessReports() throws Exception {
        role("ADMIN"); assertTrue(interceptor.preHandle(new MockHttpServletRequest("GET", "/admin/report"), new MockHttpServletResponse(), new Object()));
    }
}
