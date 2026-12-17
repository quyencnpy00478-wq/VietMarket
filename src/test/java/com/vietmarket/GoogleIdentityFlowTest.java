package com.vietmarket;

import com.vietmarket.entity.AccountStatus;
import com.vietmarket.entity.User;
import com.vietmarket.repository.UserRepository;
import com.vietmarket.security.CustomUserDetailsService;
import com.vietmarket.security.GoogleIdentityFlow;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GoogleIdentityFlowTest {
    private static final String EMAIL = "google-user@example.com";
    private static final String SUBJECT = "google-test-123";
    private final UserRepository users = mock(UserRepository.class);
    private final CustomUserDetailsService details = mock(CustomUserDetailsService.class);
    private final GoogleIdentityFlow flow = new GoogleIdentityFlow(users, details);
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final HttpSessionSecurityContextRepository sessions = new HttpSessionSecurityContextRepository();

    @Test
    void verifiedNewIdentityRequiresRegistrationAndDoesNotCreateLoginSession() throws Exception {
        callback(true);
        assertThat(response.getRedirectedUrl()).isEqualTo("/register/google");
        assertThat(GoogleIdentityFlow.pending(request.getSession()).email()).isEqualTo(EMAIL);
        assertThat(sessions.loadDeferredContext(request).get().getAuthentication()).isNull();
    }

    @Test
    void matchingEmailWithoutLinkDoesNotLogIn() throws Exception {
        when(users.existsByEmail(EMAIL)).thenReturn(true);
        callback(true);
        assertThat(response.getRedirectedUrl()).isEqualTo("/login?google=existing");
        assertThat(GoogleIdentityFlow.pending(request.getSession())).isNull();
        assertThat(sessions.loadDeferredContext(request).get().getAuthentication()).isNull();
    }

    @Test
    void linkedPendingAccountDoesNotLogIn() throws Exception {
        when(users.findByGoogleSubject(SUBJECT)).thenReturn(Optional.of(account(AccountStatus.PENDING)));
        callback(true);
        assertThat(response.getRedirectedUrl()).isEqualTo("/login?google=pending");
        assertThat(sessions.loadDeferredContext(request).get().getAuthentication()).isNull();
    }

    @Test
    void linkedBannedAccountDoesNotLogIn() throws Exception {
        when(users.findByGoogleSubject(SUBJECT)).thenReturn(Optional.of(account(AccountStatus.BANNED)));
        callback(true);
        assertThat(response.getRedirectedUrl()).isEqualTo("/login?google=blocked");
        assertThat(sessions.loadDeferredContext(request).get().getAuthentication()).isNull();
    }

    @Test
    void linkedApprovedAccountSignsInWithLocalRole() throws Exception {
        when(users.findByGoogleSubject(SUBJECT)).thenReturn(Optional.of(account(AccountStatus.APPROVED)));
        var principal = org.springframework.security.core.userdetails.User.withUsername(EMAIL)
                .password("hashed").roles("CUSTOMER").build();
        when(details.loadUserByUsername(EMAIL)).thenReturn(principal);
        callback(true);
        assertThat(response.getRedirectedUrl()).isEqualTo("/");
        var auth = sessions.loadDeferredContext(request).get().getAuthentication();
        assertThat(auth.getName()).isEqualTo(EMAIL);
        assertThat(auth.getAuthorities().stream().map(a -> a.getAuthority())).containsExactly("ROLE_CUSTOMER");
    }

    @Test
    void linkingRequiresCurrentLocalSessionAndSeparateConfirmation() throws Exception {
        var account = account(AccountStatus.APPROVED);
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(account));
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(EMAIL, null, java.util.List.of()));
        sessions.saveContext(context, request, response);
        request.getSession().setAttribute(GoogleIdentityFlow.LINK_INTENT,
                new GoogleIdentityFlow.LinkIntent(account.getId(), Instant.now().plusSeconds(60)));
        callback(true);
        assertThat(response.getRedirectedUrl()).isEqualTo("/profile/google/confirm");
        assertThat(GoogleIdentityFlow.pending(request.getSession()).linkAccountId()).isEqualTo(account.getId());
        assertThat(account.getGoogleSubject()).isNull();
    }

    @Test
    void unverifiedGoogleEmailCannotRegister() throws Exception {
        callback(false);
        assertThat(response.getRedirectedUrl()).isEqualTo("/login?google=verification");
        assertThat(GoogleIdentityFlow.pending(request.getSession())).isNull();
    }

    @Test
    void extractsHttpsPictureAndHandlesAccessDenied() throws Exception {
        var google = mock(OidcUser.class);
        when(google.getEmail()).thenReturn(EMAIL);
        when(google.getEmailVerified()).thenReturn(true);
        when(google.getSubject()).thenReturn(SUBJECT);
        when(google.getPicture()).thenReturn("https://lh3.googleusercontent.com/a/test-avatar");
        flow.onSuccess(request, response, UsernamePasswordAuthenticationToken.authenticated(google, null, java.util.List.of()));
        assertThat(response.getRedirectedUrl()).isEqualTo("/register/google");
        assertThat(GoogleIdentityFlow.pending(request.getSession()).picture())
                .isEqualTo("https://lh3.googleusercontent.com/a/test-avatar");

        var deniedResponse = new MockHttpServletResponse();
        flow.onFailure(request, deniedResponse, new OAuth2AuthenticationException(new OAuth2Error("access_denied")));
        assertThat(deniedResponse.getRedirectedUrl()).isEqualTo("/login?google=denied");
    }

    private User account(AccountStatus status) {
        var account = new User();
        account.setId(51L);
        account.setEmail(EMAIL);
        account.setEnabled(true);
        account.setAccountStatus(status);
        return account;
    }

    private void callback(boolean verified) throws Exception {
        var google = mock(OidcUser.class);
        when(google.getEmail()).thenReturn(EMAIL);
        when(google.getEmailVerified()).thenReturn(verified);
        when(google.getSubject()).thenReturn(SUBJECT);
        flow.onSuccess(request, response, UsernamePasswordAuthenticationToken.authenticated(google, null, java.util.List.of()));
    }
}
