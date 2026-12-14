// AuthSecurityConfig: route protection rules and shared filter registration for auth-service.
package com.erp.auth.config;

import com.erp.shared.security.AuthFilter;
import com.erp.shared.security.JwtVerifier;
import com.erp.shared.security.SecurityConfigSupport;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AuthSecurityConfig {

    @Bean
    public org.springframework.boot.web.servlet.FilterRegistrationBean<AuthFilter> authFilter(JwtVerifier verifier) {
        List<AuthFilter.RouteRule> rules = List.of(
                new AuthFilter.RouteRule("GET", "/api/v1/health", null, true),
                new AuthFilter.RouteRule("POST", "/api/v1/auth/login", null, true),
                new AuthFilter.RouteRule("POST", "/api/v1/auth/verify", null, true),
                new AuthFilter.RouteRule("POST", "/api/v1/auth/refresh", null, true),
                new AuthFilter.RouteRule("POST", "/api/v1/auth/google", null, true),
                new AuthFilter.RouteRule("GET", "/api-docs", null, true),
                new AuthFilter.RouteRule("GET", "/swagger-ui", null, true),
                new AuthFilter.RouteRule("POST", "/api/v1/tenants", "tenant.write", false),
                new AuthFilter.RouteRule("GET", "/api/v1/tenants", "tenant.read", false),
                new AuthFilter.RouteRule("POST", "/api/v1/users", "user.write", false),
                new AuthFilter.RouteRule("GET", "/api/v1/users", "user.read", false),
                new AuthFilter.RouteRule("POST", "/api/v1/roles", "role.write", false),
                new AuthFilter.RouteRule("GET", "/api/v1/roles", "role.read", false),
                new AuthFilter.RouteRule("*", "/api/v1/auth/me", null, false),
                new AuthFilter.RouteRule("*", "/api/v1/auth/logout", null, false),
                new AuthFilter.RouteRule("*", "/api/v1/", null, false)
        );
        return SecurityConfigSupport.authFilter(verifier, rules);
    }

    @Bean
    public org.springframework.web.client.RestTemplate restTemplate() {
        return new org.springframework.web.client.RestTemplate();
    }
}
