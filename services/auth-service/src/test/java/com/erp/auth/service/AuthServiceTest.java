// AuthServiceTest: login orchestration covering new-user provisioning and token issuing.
package com.erp.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.erp.auth.dto.TokenResponse;
import com.erp.auth.model.Role;
import com.erp.auth.model.Tenant;
import com.erp.auth.model.User;
import com.erp.auth.repository.UserRepository;
import com.erp.auth.security.GoogleLoginService;
import com.erp.auth.security.OtpService;
import com.erp.auth.security.OtpStore;
import com.erp.auth.security.TokenService;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AuthServiceTest {

    private UserRepository users;
    private OtpService otpService;
    private OtpStore otpStore;
    private TokenService tokens;
    private GoogleLoginService google;
    private TenantService tenants;
    private RoleService roles;
    private AuthService auth;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        otpService = mock(OtpService.class);
        otpStore = mock(OtpStore.class);
        tokens = mock(TokenService.class);
        google = mock(GoogleLoginService.class);
        tenants = mock(TenantService.class);
        roles = mock(RoleService.class);
        auth = new AuthService(users, otpService, otpStore, tokens, google, tenants, roles);
        when(tenants.ensureDefault()).thenReturn(new Tenant("default"));
        when(roles.ensureRole(anyString(), anyString(), any()))
                .thenAnswer(inv -> new Role(inv.getArgument(0), inv.getArgument(1), Set.of()));
        when(tokens.issuePair(any())).thenReturn(new TokenResponse("access", "refresh", "Bearer", 900));
    }

    @Test
    void startSmsLoginChecksRateAndSendsOtpForExistingUser() {
        User existing = new User("tenant-1", "ali");
        existing.linkPhone("0912");
        when(users.findByPhone("0912")).thenReturn(Optional.of(existing));
        auth.startSmsLogin("0912", "1.2.3.4");
        verify(otpStore).checkLoginRate("0912", "1.2.3.4");
        verify(otpService).issue("0912");
    }

    @Test
    void startSmsLoginProvisionsNewUserInDefaultTenant() {
        when(users.findByPhone("0913")).thenReturn(Optional.empty());
        when(users.save(any())).thenAnswer(inv -> inv.getArgument(0));
        auth.startSmsLogin("0913", "1.2.3.4");
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());
        assertThat(captor.getValue().getPhone()).isEqualTo("0913");
        assertThat(captor.getValue().getRoles()).extracting(Role::getName).containsExactly("user");
    }

    @Test
    void completeSmsLoginVerifiesCodeThenIssuesPair() {
        User existing = new User("tenant-1", "ali");
        existing.linkPhone("0912");
        when(users.findByPhone("0912")).thenReturn(Optional.of(existing));
        TokenResponse pair = auth.completeSmsLogin("0912", "123456");
        verify(otpService).verify("0912", "123456");
        assertThat(pair.accessToken()).isEqualTo("access");
    }

    @Test
    void googleLoginLinksIdentityToExistingEmailUser() {
        User existing = new User("tenant-1", "ali");
        existing.linkGoogle(null, "a@b.com");
        when(users.findByGoogleSubject("sub-9")).thenReturn(Optional.empty());
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(existing));
        when(google.verify("tok")).thenReturn(new GoogleLoginService.GoogleIdentity(
                "sub-9", "a@b.com", "true", "Ali", "client", "9999999999"));
        when(users.save(any())).thenAnswer(inv -> inv.getArgument(0));
        auth.googleLogin("tok");
        verify(users).save(existing);
        assertThat(existing.getGoogleSubject()).isEqualTo("sub-9");
    }

    @Test
    void googleLoginCreatesNewUserWhenUnknown() {
        when(users.findByGoogleSubject("sub-9")).thenReturn(Optional.empty());
        when(google.verify("tok")).thenReturn(new GoogleLoginService.GoogleIdentity(
                "sub-9", "new@b.com", "true", "New", "client", "9999999999"));
        when(users.save(any())).thenAnswer(inv -> inv.getArgument(0));
        TokenResponse pair = auth.googleLogin("tok");
        assertThat(pair.refreshToken()).isEqualTo("refresh");
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());
        assertThat(captor.getValue().getRoles()).extracting(Role::getName).containsExactly("user");
    }

    @Test
    void refreshRotatesUsingStoredUserId() {
        when(tokens.consumeRefreshToken("raw")).thenReturn("user-7");
        User user = new User("tenant-1", "ali");
        when(users.findById("user-7")).thenReturn(Optional.of(user));
        auth.refresh("raw");
        verify(tokens).issuePair(user);
    }

    @Test
    void logoutRevokesToken() {
        auth.logout("raw");
        verify(tokens).revoke("raw");
    }

    @Test
    void startSmsLoginRejectsRateLimitedClientBeforeSms() {
        org.mockito.Mockito.doThrow(new com.erp.shared.exception.RateLimitException("rate"))
                .when(otpStore).checkLoginRate("0912", "1.2.3.4");
        try {
            auth.startSmsLogin("0912", "1.2.3.4");
        } catch (Exception ignored) {
        }
        verify(otpService, never()).issue(anyString());
    }
}
