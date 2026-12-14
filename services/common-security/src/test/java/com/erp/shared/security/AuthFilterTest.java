// AuthFilterTest: public routes pass open, protected routes demand a token and route permission.
package com.erp.shared.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.erp.shared.exception.ForbiddenException;
import com.erp.shared.exception.UnauthorizedException;
import io.jsonwebtoken.Jwts;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AuthFilterTest {

    private static final String SECRET = "test-secret-key-at-least-32-bytes!!";
    private AuthFilter filter;
    private SecretKey key;

    @BeforeEach
    void setUp() {
        JwtVerifier verifier = new JwtVerifier(SECRET, "erp-auth");
        key = new SecretKeySpec(SECRET.getBytes(), "HmacSHA256");
        filter = new AuthFilter(verifier, List.of(
                new AuthFilter.RouteRule("GET", "/api/v1/health", null, true),
                new AuthFilter.RouteRule("POST", "/api/v1/invoices", "invoice.write", false),
                new AuthFilter.RouteRule("GET", "/api/v1/invoices", "invoice.read", false)
        ));
    }

    private String token(List<String> perms) {
        return Jwts.builder()
                .issuer("erp-auth")
                .subject("user-1")
                .claims(Map.of("tid", "tenant-1", "roles", List.of("user"), "perms", perms))
                .expiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(key)
                .compact();
    }

    private MockHttpServletRequest request(String method, String path) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setRequestURI(path);
        return request;
    }

    @Test
    void allowsPublicRoutesWithoutToken() throws Exception {
        MockHttpServletRequest request = request("GET", "/api/v1/health");
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void rejectsProtectedRouteWithoutToken() {
        MockHttpServletRequest request = request("GET", "/api/v1/invoices");
        assertThatThrownBy(() -> filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain()))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void populatesAuthContextForValidToken() throws Exception {
        MockHttpServletRequest request = request("GET", "/api/v1/invoices");
        request.addHeader("Authorization", "Bearer " + token(List.of("invoice.read")));
        AuthContext[] observed = new AuthContext[1];
        MockFilterChain chain = new MockFilterChain() {
            @Override
            public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res)
                    throws java.io.IOException, jakarta.servlet.ServletException {
                observed[0] = AuthContext.current().orElseThrow();
            }
        };
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        assertThat(observed[0].userId()).isEqualTo("user-1");
        assertThat(AuthContext.current()).isEmpty();
    }

    @Test
    void rejectsTokenWithoutRoutePermission() {
        MockHttpServletRequest request = request("POST", "/api/v1/invoices");
        request.addHeader("Authorization", "Bearer " + token(List.of("invoice.read")));
        assertThatThrownBy(() -> filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void wildcardPermissionGrantsEverything() throws Exception {
        MockHttpServletRequest request = request("POST", "/api/v1/invoices");
        request.addHeader("Authorization", "Bearer " + token(List.of("*")));
        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
    }
}
