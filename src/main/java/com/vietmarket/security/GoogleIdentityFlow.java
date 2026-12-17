package com.vietmarket.security;

import com.vietmarket.entity.AccountStatus;
import com.vietmarket.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.util.Locale;

@Component
@RequiredArgsConstructor
public class GoogleIdentityFlow implements OAuth2AuthorizedClientRepository {
    public static final String IDENTITY = GoogleIdentityFlow.class.getName() + ".identity";
    public static final String LINK_INTENT = GoogleIdentityFlow.class.getName() + ".link";
    private final UserRepository users;
    private final CustomUserDetailsService userDetails;
    private final HttpSessionSecurityContextRepository sessions = new HttpSessionSecurityContextRepository();

    public record LinkIntent(Long accountId, Instant expiresAt) {}
    public record Identity(String subject, String email, String name, String picture, Long linkAccountId, Instant expiresAt) {}

    public static Identity pending(HttpSession session) {
        if (session == null || !(session.getAttribute(IDENTITY) instanceof Identity identity)) return null;
        if (identity.expiresAt().isAfter(Instant.now())) return identity;
        session.removeAttribute(IDENTITY);
        return null;
    }

    public void onSuccess(HttpServletRequest request, HttpServletResponse response, Authentication oauth) throws IOException {
        var session = request.getSession();
        Object intent = session.getAttribute(LINK_INTENT);
        session.removeAttribute(LINK_INTENT);
        session.removeAttribute(IDENTITY);
        if (!(oauth.getPrincipal() instanceof OidcUser google) || !Boolean.TRUE.equals(google.getEmailVerified())
                || google.getEmail() == null || google.getEmail().length() > 150
                || google.getSubject() == null || google.getSubject().isBlank() || google.getSubject().length() > 255) {
            redirect(request, response, "/login?google=verification");
            return;
        }

        String email = google.getEmail().strip().toLowerCase(Locale.ROOT);
        String picture = safePictureUrl(google.getPicture());
        var localAuth = sessions.loadDeferredContext(request).get().getAuthentication();
        if (intent instanceof LinkIntent link) {
            var local = localAuth == null ? null : users.findByEmail(localAuth.getName()).orElse(null);
            if (local == null || !local.getId().equals(link.accountId()) || !link.expiresAt().isAfter(Instant.now())
                    || !local.isEnabled() || local.getEffectiveAccountStatus() != AccountStatus.APPROVED) {
                redirect(request, response, "/login?google=failed");
                return;
            }
            session.setAttribute(IDENTITY, new Identity(google.getSubject(), email, google.getFullName(), picture,
                    local.getId(), Instant.now().plusSeconds(600)));
            redirect(request, response, "/profile/google/confirm");
            return;
        }

        if (localAuth != null) {
            redirect(request, response, "/profile");
            return;
        }
        var account = users.findByGoogleSubject(google.getSubject()).orElse(null);
        if (account == null) {
            if (users.existsByEmail(email)) {
                redirect(request, response, "/login?google=existing");
            } else {
                session.setAttribute(IDENTITY, new Identity(google.getSubject(), email, google.getFullName(), picture,
                        null, Instant.now().plusSeconds(600)));
                redirect(request, response, "/register/google");
            }
            return;
        }
        AccountStatus status = account.getEffectiveAccountStatus();
        if (status != AccountStatus.APPROVED || !account.isEnabled()) {
            String reason = switch (status) {
                case PENDING -> "pending";
                case REJECTED -> "rejected";
                default -> "blocked";
            };
            redirect(request, response, "/login?google=" + reason);
            return;
        }
        if ((account.getAvatar() == null || account.getAvatar().isBlank()) && picture != null) {
            account.setAvatar(picture);
            users.save(account);
        }
        var principal = userDetails.loadUserByUsername(account.getEmail());
        var local = UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities());
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(local);
        sessions.saveContext(context, request, response);
        redirect(request, response, "/");
    }

    public void onFailure(HttpServletRequest request, HttpServletResponse response, AuthenticationException error)
            throws IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(LINK_INTENT);
            session.removeAttribute(IDENTITY);
        }
        if (error instanceof OAuth2AuthenticationException oauthEx
                && oauthEx.getError() != null
                && "access_denied".equalsIgnoreCase(oauthEx.getError().getErrorCode())) {
            redirect(request, response, "/login?google=denied");
            return;
        }
        redirect(request, response, "/login?google=failed");
    }

    private static String safePictureUrl(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String clean = raw.strip();
        if (!clean.startsWith("https://") || clean.length() > 255) return null;
        return clean;
    }

    private void redirect(HttpServletRequest request, HttpServletResponse response, String path) throws IOException {
        response.sendRedirect(request.getContextPath() + path);
    }

    // Authentication uses the verified ID token once. VietMarket does not call Google APIs.
    @Override
    public <T extends OAuth2AuthorizedClient> T loadAuthorizedClient(String id, Authentication principal, HttpServletRequest request) {
        return null;
    }

    @Override
    public void saveAuthorizedClient(OAuth2AuthorizedClient client, Authentication principal,
                                     HttpServletRequest request, HttpServletResponse response) {}

    @Override
    public void removeAuthorizedClient(String id, Authentication principal,
                                       HttpServletRequest request, HttpServletResponse response) {}
}
