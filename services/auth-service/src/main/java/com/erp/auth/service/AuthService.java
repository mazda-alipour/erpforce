// AuthService: orchestrates SMS OTP login, Google login, token rotation and logout.
package com.erp.auth.service;

import com.erp.auth.dto.TokenResponse;
import com.erp.auth.mapper.UserMapper;
import com.erp.auth.model.Role;
import com.erp.auth.model.User;
import com.erp.auth.repository.UserRepository;
import com.erp.auth.security.GoogleLoginService;
import com.erp.auth.security.OtpService;
import com.erp.auth.security.OtpStore;
import com.erp.auth.security.TokenService;
import com.erp.shared.exception.ForbiddenException;
import com.erp.shared.exception.NotFoundException;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository users;
    private final OtpService otpService;
    private final OtpStore otpStore;
    private final TokenService tokens;
    private final GoogleLoginService google;
    private final TenantService tenants;
    private final RoleService roles;

    public AuthService(UserRepository users,
                       OtpService otpService,
                       OtpStore otpStore,
                       TokenService tokens,
                       GoogleLoginService google,
                       TenantService tenants,
                       RoleService roles) {
        this.users = users;
        this.otpService = otpService;
        this.otpStore = otpStore;
        this.tokens = tokens;
        this.google = google;
        this.tenants = tenants;
        this.roles = roles;
    }

    public void startSmsLogin(String phone, String clientIp) {
        otpStore.checkLoginRate(phone, clientIp);
        findOrCreateByPhone(phone);
        otpService.issue(phone);
    }

    public TokenResponse completeSmsLogin(String phone, String code) {
        otpService.verify(phone, code);
        User user = findOrCreateByPhone(phone);
        return tokens.issuePair(user);
    }

    public TokenResponse googleLogin(String idToken) {
        GoogleLoginService.GoogleIdentity identity = google.verify(idToken);
        User user = users.findByGoogleSubject(identity.sub())
                .or(() -> identity.email() != null ? users.findByEmail(identity.email()) : java.util.Optional.empty())
                .orElseGet(() -> createGoogleUser(identity));
        user.linkGoogle(identity.sub(), identity.email());
        return tokens.issuePair(users.save(user));
    }

    public TokenResponse refresh(String refreshToken) {
        String userId = tokens.consumeRefreshToken(refreshToken);
        User user = users.findById(userId).orElseThrow(() -> new NotFoundException("user not found"));
        return tokens.issuePair(user);
    }

    public void logout(String refreshToken) {
        tokens.revoke(refreshToken);
    }

    public com.erp.auth.dto.UserView me(String userId) {
        User user = users.findById(userId).orElseThrow(() -> new NotFoundException("user not found"));
        return UserMapper.toView(user);
    }

    private User findOrCreateByPhone(String phone) {
        return users.findByPhone(phone).orElseGet(() -> {
            User user = new User(tenants.ensureDefault().getId(), "user " + phone);
            user.linkPhone(phone);
            Role member = roles.ensureRole(user.getTenantId(), "user", Set.of());
            user.setRoles(Set.of(member));
            return users.save(user);
        });
    }

    private User createGoogleUser(GoogleLoginService.GoogleIdentity identity) {
        User user = new User(tenants.ensureDefault().getId(),
                identity.name() == null ? "google user" : identity.name());
        Role member = roles.ensureRole(user.getTenantId(), "user", Set.of());
        user.setRoles(Set.of(member));
        return user;
    }
}
