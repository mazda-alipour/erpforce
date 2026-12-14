// SecurityConfigSupport: registers the shared filters with each service's servlet chain in one place.
package com.erp.shared.security;

import java.util.List;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SecurityConfigSupport {

    @Bean
    public FilterRegistrationBean<CorrelationFilter> correlationFilter() {
        return new FilterRegistrationBean<>(new CorrelationFilter());
    }

    public static FilterRegistrationBean<AuthFilter> authFilter(JwtVerifier verifier, List<AuthFilter.RouteRule> rules) {
        return new FilterRegistrationBean<>(new AuthFilter(verifier, rules));
    }
}
