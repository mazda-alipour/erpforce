// BlogSecurityConfig: route protection for the platform blog.
//
// Two kinds of callers reach this service through the core gateway:
//   * anonymous readers   → /api/v1/blog/public/**  (GET/POST, no token: comments,
//     newsletter and the view counter live here too);
//   * staff / approved authors → everything else (JWT + a blog.* permission).
// The ops watchdog calls /api/v1/blog/internal/publish-due directly and proves
// itself with X-Internal-Token instead of a user JWT.
//
// Order matters: the route rules below are scanned first-match-wins, so the
// specific prefixes must come before the catch-all /api/v1/blog/ rule.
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
                new AuthFilter.RouteRule("*", "/api/v1/blog/public/*", null, true),
                // watchdog endpoint: guarded by X-Internal-Token inside the controller
                new AuthFilter.RouteRule("POST", "/api/v1/blog/internal/publish-due", null, true),
                // editorial surface (review decisions, queues, comment moderation)
                new AuthFilter.RouteRule("*", "/api/v1/blog/review/", "blog.review", false),
                new AuthFilter.RouteRule("*", "/api/v1/blog/comments/", "blog.review", false),
                // administration: author approval, newsletter, taxonomy, statistics
                new AuthFilter.RouteRule("*", "/api/v1/blog/authors/", "blog.admin", false),
                new AuthFilter.RouteRule("*", "/api/v1/blog/stats/", "blog.admin", false),
                new AuthFilter.RouteRule("*", "/api/v1/blog/newsletter/", "blog.admin", false),
                new AuthFilter.RouteRule("*", "/api/v1/blog/categories/", "blog.admin", false),
                new AuthFilter.RouteRule("*", "/api/v1/blog/tags/", "blog.admin", false),
                // authoring: approved contributors write, staff publish
                new AuthFilter.RouteRule("*", "/api/v1/blog/author/", "blog.write", false),
                new AuthFilter.RouteRule("*", "/api/v1/blog/", "blog.write", false)
        );
        return SecurityConfigSupport.authFilter(verifier, rules);
    }
}
