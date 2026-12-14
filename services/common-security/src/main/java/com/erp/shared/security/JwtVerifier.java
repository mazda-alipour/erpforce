// JwtVerifier: validates HS256 access tokens issued by auth-service and extracts the shared claims.
package com.erp.shared.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import java.util.List;
import java.util.Set;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtVerifier {

    private final SecretKey key;
    private final String expectedIssuer;

    public JwtVerifier(@Value("${erp.jwt.secret}") String secret,
                       @Value("${erp.jwt.issuer:erp-auth}") String expectedIssuer) {
        this.key = new SecretKeySpec(secret.getBytes(), "HmacSHA256");
        this.expectedIssuer = expectedIssuer;
    }

    public AuthContext verify(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(expectedIssuer)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return toContext(claims);
        } catch (ExpiredJwtException exc) {
            throw new com.erp.shared.exception.UnauthorizedException("token expired");
        } catch (JwtException | IllegalArgumentException exc) {
            throw new com.erp.shared.exception.UnauthorizedException("invalid token");
        }
    }

    private AuthContext toContext(Claims claims) {
        List<String> roles = claims.get("roles", List.class) == null ? List.of() : claims.get("roles", List.class);
        List<String> permissions = claims.get("perms", List.class) == null ? List.of() : claims.get("perms", List.class);
        return new AuthContext(
                claims.getSubject(),
                String.valueOf(claims.get("tid", String.class)),
                Set.copyOf(roles),
                Set.copyOf(permissions)
        );
    }
}
