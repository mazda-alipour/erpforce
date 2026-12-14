// TokenServiceTest: token pair contract including rotation and revocation semantics.
package com.erp.auth.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.erp.auth.model.RefreshToken;
import com.erp.auth.model.Role;
import com.erp.auth.model.User;
import com.erp.auth.repository.RefreshTokenRepository;
import com.erp.shared.exception.UnauthorizedException;
import com.erp.shared.security.JwtVerifier;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class TokenServiceTest {

    private RefreshTokenRepository repository;
    private TokenService service;
    private JwtVerifier verifier;

    @BeforeEach
    void setUp() {
        repository = mock(RefreshTokenRepository.class);
        service = new TokenService(repository, "secret-key-for-tests-at-least-32-bytes!", "erp-auth", 900, 1209600);
        verifier = new JwtVerifier("secret-key-for-tests-at-least-32-bytes!", "erp-auth");
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private User user() {
        User user = new User("tenant-1", "ali");
        user.linkPhone("0912");
        user.setRoles(Set.of(new Role("tenant-1", "admin", Set.of("invoice.read", "invoice.write"))));
        return user;
    }

    @Test
    void issuedAccessTokenCarriesClaims() {
        String access = service.issueAccessToken(user());
        com.erp.shared.security.AuthContext context = verifier.verify(access);
        assertThat(context.userId()).isNotBlank();
        assertThat(context.tenantId()).isEqualTo("tenant-1");
        assertThat(context.roles()).containsExactly("admin");
        assertThat(context.permissions()).contains("invoice.read");
    }

    @Test
    void issuePairReturnsAccessAndRawRefresh() {
        var pair = service.issuePair(user());
        assertThat(pair.accessToken()).isNotBlank();
        assertThat(pair.refreshToken()).hasSize(96);
        assertThat(pair.expiresIn()).isEqualTo(900);
    }

    @Test
    void refreshRotationRevokesOldToken() {
        var pair = service.issuePair(user());
        RefreshToken stored = new RefreshToken("user-1", pair.refreshToken(), Instant.now().plusSeconds(60));
        when(repository.findByTokenHash(any())).thenReturn(Optional.of(stored));
        String userId = service.consumeRefreshToken(pair.refreshToken());
        assertThat(userId).isEqualTo("user-1");
        assertThat(stored.isRevoked()).isTrue();
        assertThatThrownBy(() -> service.consumeRefreshToken(pair.refreshToken()))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void expiredRefreshTokenIsRejected() {
        RefreshToken expired = new RefreshToken("user-1", "abc", Instant.now().minusSeconds(60));
        when(repository.findByTokenHash(any())).thenReturn(Optional.of(expired));
        assertThatThrownBy(() -> service.consumeRefreshToken("abc")).isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void revokedRefreshTokenIsRejected() {
        RefreshToken revoked = new RefreshToken("user-1", "abc", Instant.now().plusSeconds(60));
        revoked.revoke();
        when(repository.findByTokenHash(any())).thenReturn(Optional.of(revoked));
        assertThatThrownBy(() -> service.consumeRefreshToken("abc")).isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void revokeMarksTokenRevoked() {
        RefreshToken stored = new RefreshToken("user-1", "abc", Instant.now().plusSeconds(60));
        when(repository.findByTokenHash(any())).thenReturn(Optional.of(stored));
        service.revoke("raw-token-value");
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        org.mockito.Mockito.verify(repository).save(captor.capture());
        assertThat(captor.getValue().isRevoked()).isTrue();
    }
}
