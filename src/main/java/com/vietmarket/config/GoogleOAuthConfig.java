package com.vietmarket.config;

import com.vietmarket.security.GoogleIdentityFlow;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;

@Configuration
@Conditional(GoogleOAuthConfig.ConfiguredCondition.class)
public class GoogleOAuthConfig {

    public static boolean isConfigured(Environment env) {
        String clientId = env.getProperty("google.client-id");
        String clientSecret = env.getProperty("google.client-secret");
        return clientId != null && !clientId.isBlank() && clientSecret != null && !clientSecret.isBlank();
    }

    public static class ConfiguredCondition implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            return isConfigured(context.getEnvironment());
        }
    }

    @Bean
    @Order(1)
    SecurityFilterChain googleFilterChain(HttpSecurity http, Environment env, GoogleIdentityFlow flow) throws Exception {
        var registration = CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId(env.getRequiredProperty("google.client-id").strip())
                .clientSecret(env.getRequiredProperty("google.client-secret").strip())
                .scope("openid", "email", "profile")
                .build();
        var registrations = new InMemoryClientRegistrationRepository(registration);
        var selectAccountResolver = new DefaultOAuth2AuthorizationRequestResolver(registrations, "/oauth2/authorization");
        selectAccountResolver.setAuthorizationRequestCustomizer(builder ->
                builder.additionalParameters(params -> params.put("prompt", "select_account")));

        return http.securityMatcher("/oauth2/authorization/google", "/login/oauth2/code/google")
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .securityContext(context -> context.securityContextRepository(new RequestAttributeSecurityContextRepository()))
                .oauth2Login(login -> login
                        .clientRegistrationRepository(registrations)
                        .authorizedClientRepository(flow)
                        .authorizationEndpoint(endpoint -> endpoint.authorizationRequestResolver(selectAccountResolver))
                        .loginPage("/login")
                        .successHandler(flow::onSuccess)
                        .failureHandler(flow::onFailure))
                .build();
    }
}
