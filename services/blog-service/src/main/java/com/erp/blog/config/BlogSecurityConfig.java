// BlogSecurityConfig: route protection for the platform blog.
//
// The gateway exposes a service as /api/v1/{service}/{path} and forwards to
// {service}/api/v1/{path} — so this service's controllers live directly under
// /api/v1 (there is no extra "blog" segment in the backend paths):
//
//   * anonymous readers   → /api/v1/public/**   (GET for reads, POST for comment,
//     newsletter opt-in and the view counter);
//   * staff / approved authors → everything else (JWT + a blog.* permission).
// The ops watchdog calls /api/v1/internal/publish-due and proves itself with
// X-Internal-Token instead of a user JWT.
//
// Order matters: the route rules below are scanned first-match-wins, so the
// specific prefixes must come before the catch-all /api/v1/ rule.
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
                // public site: reads, comments, newsletter, view counter
                new AuthFilter.RouteRule("*", "/api/v1/public/*", null, true),
                // watchdog endpoint: guarded by X-Internal-Token inside the controller
                new AuthFilter.RouteRule("POST", "/api/v1/internal/publish-due", null, true),
                // editorial surface (review decisions, queues, comment moderation)
                new AuthFilter.RouteRule("*", "/api/v1/review/", "blog.review", false),
                new AuthFilter.RouteRule("*", "/api/v1/comments/", "blog.review", false),
                // administration: author approval, newsletter, taxonomy, statistics
                new AuthFilter.RouteRule("*", "/api/v1/authors/", "blog.admin", false),
                new AuthFilter.RouteRule("*", "/api/v1/stats/", "blog.admin", false),
                new AuthFilter.RouteRule("*", "/api/v1/newsletter/", "blog.admin", false),
                new AuthFilter.RouteRule("*", "/api/v1/categories/", "blog.admin", false),
                new AuthFilter.RouteRule("*", "/api/v1/tags/", "blog.admin", false),
                // authoring: approved contributors write, staff publish
                new AuthFilter.RouteRule("*", "/api/v1/author/", "blog.write", false),
                new AuthFilter.RouteRule("*", "/api/v1/", "blog.write", false)
        );
        return SecurityConfigSupport.authFilter(verifier, rules);
    }
}
