// AccountingSecurityConfig: route protection rules for accounting-service.
package com.erp.accounting.config;

import com.erp.shared.security.AuthFilter;
import com.erp.shared.security.JwtVerifier;
import com.erp.shared.security.SecurityConfigSupport;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AccountingSecurityConfig {

    @Bean
    public org.springframework.boot.web.servlet.FilterRegistrationBean<AuthFilter> authFilter(JwtVerifier verifier) {
        List<AuthFilter.RouteRule> rules = List.of(
                new AuthFilter.RouteRule("GET", "/api/v1/health", null, true),
                new AuthFilter.RouteRule("GET", "/api-docs", null, true),
                new AuthFilter.RouteRule("GET", "/swagger-ui", null, true),
                new AuthFilter.RouteRule("GET", "/api/v1/accounting", "accounting.read", false),
                new AuthFilter.RouteRule("POST", "/api/v1/accounting", "accounting.write", false),
                new AuthFilter.RouteRule("*", "/api/v1/", "accounting.read", false)
        );
        return SecurityConfigSupport.authFilter(verifier, rules);
    }
}
