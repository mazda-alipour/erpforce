// GoogleLoginService: verifies Google id tokens through the documented tokeninfo endpoint.
package com.erp.auth.security;

import com.erp.shared.exception.UnauthorizedException;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class GoogleLoginService {

    private final RestTemplate restTemplate;
    private final String clientId;
    private final String tokenInfoUrl;

    public GoogleLoginService(RestTemplate restTemplate,
                              @Value("${erp.google.client-id:}") String clientId,
                              @Value("${erp.google.tokeninfo-url:https://oauth2.googleapis.com/tokeninfo?id_token=}") String tokenInfoUrl) {
        this.restTemplate = restTemplate;
        this.clientId = clientId;
        this.tokenInfoUrl = tokenInfoUrl;
    }

    public GoogleIdentity verify(String idToken) {
        if (clientId == null || clientId.isBlank()) {
            throw new UnauthorizedException("Google login is not configured");
        }
        GoogleIdentity identity;
        try {
            identity = restTemplate.getForObject(tokenInfoUrl + idToken, GoogleIdentity.class);
        } catch (Exception exc) {
            throw new UnauthorizedException("Google token verification failed");
        }
        if (identity == null || identity.sub() == null) {
            throw new UnauthorizedException("Google token verification failed");
        }
        if (!clientId.equals(identity.aud())) {
            throw new UnauthorizedException("Google token was issued for another client");
        }
        if (identity.exp() == null || Long.parseLong(identity.exp()) < Instant.now().getEpochSecond()) {
            throw new UnauthorizedException("Google token is expired");
        }
        return identity;
    }

    public record GoogleIdentity(String sub, String email, String email_verified, String name, String aud, String exp) {
    }
}
