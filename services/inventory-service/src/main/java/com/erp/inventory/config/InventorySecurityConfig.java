// InventorySecurityConfig: route protection rules for inventory-service.
package com.erp.inventory.config;

import com.erp.shared.security.AuthFilter;
import com.erp.shared.security.JwtVerifier;
import com.erp.shared.security.SecurityConfigSupport;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class InventorySecurityConfig {

    @Bean
    public org.springframework.boot.web.servlet.FilterRegistrationBean<AuthFilter> authFilter(JwtVerifier verifier) {
        List<AuthFilter.RouteRule> rules = List.of(
                new AuthFilter.RouteRule("GET", "/api/v1/health", null, true),
                new AuthFilter.RouteRule("GET", "/api-docs", null, true),
                new AuthFilter.RouteRule("GET", "/swagger-ui", null, true),
                new AuthFilter.RouteRule("GET", "/api/v1/products", "inventory.read", false),
                new AuthFilter.RouteRule("POST", "/api/v1/products", "inventory.write", false),
                new AuthFilter.RouteRule("GET", "/api/v1/warehouses", "inventory.read", false),
                new AuthFilter.RouteRule("POST", "/api/v1/warehouses", "inventory.write", false),
                new AuthFilter.RouteRule("GET", "/api/v1/stock", "inventory.read", false),
                new AuthFilter.RouteRule("*", "/api/v1/", "inventory.write", false)
        );
        return SecurityConfigSupport.authFilter(verifier, rules);
    }
}
