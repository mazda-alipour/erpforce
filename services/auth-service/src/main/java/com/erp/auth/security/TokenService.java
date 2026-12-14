// TokenService: issues HS256 access tokens and manages rotating refresh tokens.
package com.erp.auth.security;

import com.erp.auth.model.RefreshToken;
import com.erp.auth.model.User;
import com.erp.auth.repository.RefreshTokenRepository;
import com.erp.shared.exception.UnauthorizedException;
import io.jsonwebtoken.Jwts;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class TokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokens;
    private final SecretKey key;
    private final String issuer;
    private final long accessTtlSeconds;
    private final long refreshTtlSeconds;

    public TokenService(RefreshTokenRepository refreshTokens,
                        @Value("${erp.jwt.secret}") String secret,
                        @Value("${erp.jwt.issuer:erp-auth}") String issuer,
                        @Value("${erp.jwt.access-ttl-seconds:900}") long accessTtlSeconds,
                        @Value("${erp.jwt.refresh-ttl-seconds:1209600}") long refreshTtlSeconds) {
        this.refreshTokens = refreshTokens;
        this.key = new SecretKeySpec(secret.getBytes(), "HmacSHA256");
        this.issuer = issuer;
        this.accessTtlSeconds = accessTtlSeconds;
        this.refreshTtlSeconds = refreshTtlSeconds;
    }

    public String issueAccessToken(User user) {
        Set<String> roles = user.getRoles().stream().map(role -> role.getName()).collect(Collectors.toSet());
        Set<String> permissions = user.getRoles().stream()
                .flatMap(role -> role.getPermissions().stream())
                .collect(Collectors.toSet());
        return Jwts.builder()
                .issuer(issuer)
                .subject(user.getId())
                .claim("tid", user.getTenantId())
                .claim("roles", List.copyOf(roles))
                .claim("perms", List.copyOf(permissions))
                .expiration(Date.from(Instant.now().plusSeconds(accessTtlSeconds)))
                .signWith(key)
                .compact();
    }

    public String issueRefreshToken(String userId) {
        byte[] bytes = new byte[48];
        RANDOM.nextBytes(bytes);
        String raw = HexFormat.of().formatHex(bytes);
        refreshTokens.save(new RefreshToken(userId, hash(raw), Instant.now().plusSeconds(refreshTtlSeconds)));
        return raw;
    }

    public com.erp.auth.dto.TokenResponse issuePair(User user) {
        return new com.erp.auth.dto.TokenResponse(
                issueAccessToken(user), issueRefreshToken(user.getId()), "Bearer", accessTtlSeconds);
    }

    public String consumeRefreshToken(String rawRefreshToken) {
        RefreshToken stored = refreshTokens.findByTokenHash(hash(rawRefreshToken))
                .orElseThrow(() -> new UnauthorizedException("unknown refresh token"));
        if (stored.isRevoked() || stored.getExpiresAt().isBefore(Instant.now())) {
            throw new UnauthorizedException("refresh token is expired or revoked");
        }
        stored.revoke();
        refreshTokens.save(stored);
        return stored.getUserId();
    }

    public void revoke(String rawRefreshToken) {
        refreshTokens.findByTokenHash(hash(rawRefreshToken))
                .ifPresent(token -> {
                    token.revoke();
                    refreshTokens.save(token);
                });
    }

    private String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes()));
        } catch (NoSuchAlgorithmException exc) {
            throw new IllegalStateException(exc);
        }
    }
}
