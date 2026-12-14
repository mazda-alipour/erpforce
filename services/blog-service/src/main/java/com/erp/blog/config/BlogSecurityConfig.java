// BlogSecurityConfig: route protection for the platform blog.
//
// The gateway exposes a service as /api/v1/{service}/{path} and forwards to
// {service}/api/v1/{path} — so this service's controllers live directly under
// /api/v1 (there is no extra "blog" segment in the backend paths):
//
//   * anonymous readers → /api/v1/public/** (GET reads, POST comment, newsletter
//     opt-in, view/like counters);
//   * the ops watchdog → /api/v1/internal/publish-due, proving itself with
//     X-Internal-Token inside the controller;
//   * everything else needs a bearer token. Fine-grained rights (blog.write,
//     blog.review, blog.admin) are checked in the service layer, so an approved
//     contributor can write while only an editor can publish — the same pattern
//     the other services use.
package com.erp.blog.config;

import com.erp.shared.security.AuthFilter;
import com.erp.shared.security.JwtVerifier;
import com.erp.shared.security.SecurityConfigSupport;
import java.util.List;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BlogSecurityConfig {

    @Bean
    public FilterRegistrationBean<AuthFilter> authFilter(JwtVerifier verifier) {
        List<AuthFilter.RouteRule> rules = List.of(
                new AuthFilter.RouteRule("GET", "/api/v1/health", null, true),
                new AuthFilter.RouteRule("GET", "/api-docs", null, true),
                new AuthFilter.RouteRule("GET", "/swagger-ui", null, true),
                // public site: reads, comments, newsletter, view/like counters
                new AuthFilter.RouteRule("*", "/api/v1/public/*", null, true),
                // watchdog: guarded by X-Internal-Token in the controller
                new AuthFilter.RouteRule("POST", "/api/v1/internal/publish-due", null, true),
                // everything else requires a valid token
                new AuthFilter.RouteRule("*", "/api/v1/", null, false)
        );
        return SecurityConfigSupport.authFilter(verifier, rules);
    }
}