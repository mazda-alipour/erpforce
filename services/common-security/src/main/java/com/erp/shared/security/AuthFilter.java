// AuthFilter: validates the bearer token on every request, enforces route permissions and populates AuthContext.
package com.erp.shared.security;

import com.erp.shared.exception.ForbiddenException;
import com.erp.shared.exception.UnauthorizedException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.slf4j.MDC;
import org.springframework.http.HttpMethod;
import org.springframework.web.filter.OncePerRequestFilter;

public class AuthFilter extends OncePerRequestFilter {

    private final JwtVerifier verifier;
    private final List<RouteRule> rules;

    public AuthFilter(JwtVerifier verifier, List<RouteRule> rules) {
        this.verifier = verifier;
        this.rules = rules;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (HttpMethod.OPTIONS.matches(request.getMethod()) || isPublic(request)) {
            chain.doFilter(request, response);
            return;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new UnauthorizedException("missing bearer token");
        }
        AuthContext context = verifier.verify(header.substring(7));
        requirePermission(request, context);
        AuthContext.set(context);
        MDC.put("tenantId", context.tenantId());
        try {
            chain.doFilter(request, response);
        } finally {
            AuthContext.clear();
            MDC.remove("tenantId");
        }
    }

    private boolean isPublic(HttpServletRequest request) {
        return rules.stream().anyMatch(rule -> rule.matches(request) && rule.publicRoute());
    }

    private void requirePermission(HttpServletRequest request, AuthContext context) {
        rules.stream()
                .filter(rule -> rule.matches(request))
                .findFirst()
                .ifPresent(rule -> {
                    if (rule.requiredPermission() != null && !context.hasPermission(rule.requiredPermission())) {
                        throw new ForbiddenException("missing permission " + rule.requiredPermission());
                    }
                });
    }

    public record RouteRule(String method, String pathPattern, String requiredPermission, boolean publicRoute) {
        public boolean matches(HttpServletRequest request) {
            boolean methodMatches = method.equals("*") || method.equals(request.getMethod());
            if (!methodMatches) {
                return false;
            }
            String uri = request.getRequestURI();
            if (pathPattern.endsWith("/*")) {
                return uri.startsWith(pathPattern.substring(0, pathPattern.length() - 2));
            }
            return uri.equals(pathPattern);
        }
    }
}
