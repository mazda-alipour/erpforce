// NotificationSecurityConfig: route protection rules for notification-service.
package com.erp.notification.config;

import com.erp.shared.security.AuthFilter;
import com.erp.shared.security.JwtVerifier;
import com.erp.shared.security.SecurityConfigSupport;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NotificationSecurityConfig {

    @Bean
    public org.springframework.boot.web.servlet.FilterRegistrationBean<AuthFilter> authFilter(JwtVerifier verifier) {
        List<AuthFilter.RouteRule> rules = List.of(
                new AuthFilter.RouteRule("GET", "/api/v1/health", null, true),
                new AuthFilter.RouteRule("GET", "/api-docs", null, true),
                new AuthFilter.RouteRule("GET", "/swagger-ui", null, true),
                new AuthFilter.RouteRule("POST", "/api/v1/notifications", "notification.write", false),
                new AuthFilter.RouteRule("GET", "/api/v1/notifications", "notification.read", false),
                new AuthFilter.RouteRule("*", "/api/v1/in-app", null, false),
                new AuthFilter.RouteRule("*", "/api/v1/", "notification.read", false)
        );
        return SecurityConfigSupport.authFilter(verifier, rules);
    }
}
