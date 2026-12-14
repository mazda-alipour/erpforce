// AuthController: login endpoints for SMS OTP, Google, refresh and logout.
package com.erp.auth.api;

import com.erp.auth.dto.GoogleLoginRequest;
import com.erp.auth.dto.LoginRequest;
import com.erp.auth.dto.RefreshRequest;
import com.erp.auth.dto.TokenResponse;
import com.erp.auth.dto.UserView;
import com.erp.auth.dto.VerifyOtpRequest;
import com.erp.shared.security.AuthContext;
import com.erp.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/login")
    @ResponseStatus(HttpStatus.OK)
    public Map<String, Object> login(@jakarta.validation.Valid @RequestBody LoginRequest request,
                                     HttpServletRequest http) {
        auth.startSmsLogin(request.phone(), clientIp(http));
        return Map.of("sent", true);
    }

    @PostMapping("/verify")
    @ResponseStatus(HttpStatus.OK)
    public TokenResponse verify(@jakarta.validation.Valid @RequestBody VerifyOtpRequest request) {
        return auth.completeSmsLogin(request.phone(), request.code());
    }

    @PostMapping("/google")
    @ResponseStatus(HttpStatus.OK)
    public TokenResponse google(@jakarta.validation.Valid @RequestBody GoogleLoginRequest request) {
        return auth.googleLogin(request.idToken());
    }

    @PostMapping("/refresh")
    @ResponseStatus(HttpStatus.OK)
    public TokenResponse refresh(@jakarta.validation.Valid @RequestBody RefreshRequest request) {
        return auth.refresh(request.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@jakarta.validation.Valid @RequestBody RefreshRequest request) {
        auth.logout(request.refreshToken());
    }

    @GetMapping("/me")
    public UserView me() {
        AuthContext context = AuthContext.current().orElseThrow(
                () -> new com.erp.shared.exception.UnauthorizedException("missing token"));
        return auth.me(context.userId());
    }

    private String clientIp(HttpServletRequest http) {
        String forwarded = http.getHeader("X-Forwarded-For");
        return forwarded != null && !forwarded.isBlank() ? forwarded.split(",")[0].trim() : http.getRemoteAddr();
    }
}
