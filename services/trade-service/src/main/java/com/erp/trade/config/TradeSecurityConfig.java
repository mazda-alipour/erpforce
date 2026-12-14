// TradeSecurityConfig: route protection rules for trade-service.
package com.erp.trade.config;

import com.erp.shared.security.AuthFilter;
import com.erp.shared.security.JwtVerifier;
import com.erp.shared.security.SecurityConfigSupport;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TradeSecurityConfig {

    @Bean
    public org.springframework.boot.web.servlet.FilterRegistrationBean<AuthFilter> authFilter(JwtVerifier verifier) {
        List<AuthFilter.RouteRule> rules = List.of(
                new AuthFilter.RouteRule("GET", "/api/v1/health", null, true),
                new AuthFilter.RouteRule("GET", "/api-docs", null, true),
                new AuthFilter.RouteRule("GET", "/swagger-ui", null, true),
                new AuthFilter.RouteRule("GET", "/api/v1/customers", "trade.read", false),
                new AuthFilter.RouteRule("POST", "/api/v1/customers", "trade.write", false),
                new AuthFilter.RouteRule("GET", "/api/v1/suppliers", "trade.read", false),
                new AuthFilter.RouteRule("POST", "/api/v1/suppliers", "trade.write", false),
                new AuthFilter.RouteRule("GET", "/api/v1/sales-invoices", "trade.read", false),
                new AuthFilter.RouteRule("POST", "/api/v1/sales-invoices", "trade.write", false),
                new AuthFilter.RouteRule("POST", "/api/v1/sales-invoices/*/confirm", "trade.confirm", false),
                new AuthFilter.RouteRule("GET", "/api/v1/purchase-invoices", "trade.read", false),
                new AuthFilter.RouteRule("POST", "/api/v1/purchase-invoices", "trade.write", false),
                new AuthFilter.RouteRule("POST", "/api/v1/purchase-invoices/*/confirm", "trade.confirm", false),
                new AuthFilter.RouteRule("*", "/api/v1/", "trade.read", false)
        );
        return SecurityConfigSupport.authFilter(verifier, rules);
    }
}
