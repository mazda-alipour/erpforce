// FileSecurityConfig: route protection rules for file-service.
package com.erp.file.config;

import com.erp.shared.security.AuthFilter;
import com.erp.shared.security.JwtVerifier;
import com.erp.shared.security.SecurityConfigSupport;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FileSecurityConfig {

    @Bean
    public org.springframework.boot.web.servlet.FilterRegistrationBean<AuthFilter> authFilter(JwtVerifier verifier) {
        List<AuthFilter.RouteRule> rules = List.of(
                new AuthFilter.RouteRule("GET", "/api/v1/health", null, true),
                new AuthFilter.RouteRule("GET", "/api-docs", null, true),
                new AuthFilter.RouteRule("GET", "/swagger-ui", null, true),
                new AuthFilter.RouteRule("POST", "/api/v1/files", "file.write", false),
                new AuthFilter.RouteRule("GET", "/api/v1/files", "file.read", false),
                new AuthFilter.RouteRule("DELETE", "/api/v1/files", "file.write", false),
                new AuthFilter.RouteRule("POST", "/api/v1/assets", "file.write", false),
                new AuthFilter.RouteRule("*", "/api/v1/", "file.read", false)
        );
        return SecurityConfigSupport.authFilter(verifier, rules);
    }
}
