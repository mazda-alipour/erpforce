// IntegrationSecurityConfig: route protection rules for integration-service.
package com.erp.integration.config;

import com.erp.shared.security.AuthFilter;
import com.erp.shared.security.JwtVerifier;
import com.erp.shared.security.SecurityConfigSupport;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IntegrationSecurityConfig {

    @Bean
    public org.springframework.boot.web.servlet.FilterRegistrationBean<AuthFilter> authFilter(JwtVerifier verifier) {
        List<AuthFilter.RouteRule> rules = List.of(
                new AuthFilter.RouteRule("GET", "/api/v1/health", null, true),
                new AuthFilter.RouteRule("GET", "/api-docs", null, true),
                new AuthFilter.RouteRule("GET", "/swagger-ui", null, true),
                new AuthFilter.RouteRule("GET", "/api/v1/imports", "import.read", false),
                new AuthFilter.RouteRule("POST", "/api/v1/imports/sessions", "import.write", false),
                new AuthFilter.RouteRule("POST", "/api/v1/imports/sessions/*/commit", "import.commit", false),
                new AuthFilter.RouteRule("*", "/api/v1/", "import.read", false)
        );
        return SecurityConfigSupport.authFilter(verifier, rules);
    }
}
