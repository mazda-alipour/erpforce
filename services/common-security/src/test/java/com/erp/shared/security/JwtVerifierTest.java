// JwtVerifierTest: contract tests for access token verification and claim extraction.
package com.erp.shared.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

class JwtVerifierTest {

    private static final String SECRET = "test-secret-key-at-least-32-bytes!!";
    private JwtVerifier verifier;
    private SecretKey signerKey;

    @BeforeEach
    void setUp() {
        verifier = new JwtVerifier(SECRET, "erp-auth");
        signerKey = new SecretKeySpec(SECRET.getBytes(), "HmacSHA256");
    }

    private String token(Map<String, Object> claims, Date expiry) {
        return Jwts.builder()
                .issuer("erp-auth")
                .subject("user-1")
                .claims(claims)
                .expiration(expiry)
                .signWith(signerKey)
                .compact();
    }

    @Test
    void verifiesValidTokenAndExtractsClaims() {
        String token = token(Map.of("tid", "tenant-1", "roles", List.of("admin"), "perms", List.of("invoice.read")),
                Date.from(Instant.now().plusSeconds(60)));
        AuthContext context = verifier.verify(token);
        assertThat(context.userId()).isEqualTo("user-1");
        assertThat(context.tenantId()).isEqualTo("tenant-1");
        assertThat(context.roles()).containsExactly("admin");
        assertThat(context.permissions()).containsExactly("invoice.read");
    }

    @Test
    void rejectsExpiredToken() {
        String token = token(Map.of("tid", "tenant-1"), Date.from(Instant.now().minusSeconds(60)));
        assertThatThrownBy(() -> verifier.verify(token)).isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void rejectsTamperedSignature() {
        String token = token(Map.of("tid", "tenant-1"), Date.from(Instant.now().plusSeconds(60)));
        String tampered = token.substring(0, token.length() - 4) + "AAAA";
        assertThatThrownBy(() -> verifier.verify(tampered)).isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void rejectsWrongIssuer() {
        JwtVerifier strict = new JwtVerifier(SECRET, "other-issuer");
        String token = token(Map.of("tid", "tenant-1"), Date.from(Instant.now().plusSeconds(60)));
        assertThatThrownBy(() -> strict.verify(token)).isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void treatsMissingRoleClaimsAsEmptySets() {
        String token = token(Map.of("tid", "tenant-1"), Date.from(Instant.now().plusSeconds(60)));
        AuthContext context = verifier.verify(token);
        assertThat(context.roles()).isEmpty();
        assertThat(context.permissions()).isEmpty();
    }
}
