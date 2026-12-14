// GoogleLoginServiceTest: id token verification against the tokeninfo endpoint.
package com.erp.auth.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.erp.shared.exception.UnauthorizedException;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class GoogleLoginServiceTest {

    private static final String CLIENT_ID = "google-client-id";
    private GoogleLoginService service;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplate();
        server = MockRestServiceServer.bindTo(restTemplate).build();
        service = new GoogleLoginService(restTemplate, CLIENT_ID,
                "https://oauth2.googleapis.com/tokeninfo?id_token=");
    }

    private void expectTokenInfo(String body) {
        server.expect(requestTo("https://oauth2.googleapis.com/tokeninfo?id_token=token-123"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
    }

    @Test
    void verifiesValidToken() {
        expectTokenInfo("""
                {"sub":"sub-1","email":"a@b.com","email_verified":"true","name":"Ali","aud":"%s","exp":"%d"}
                """.formatted(CLIENT_ID, Instant.now().plusSeconds(3600).getEpochSecond()));
        GoogleLoginService.GoogleIdentity identity = service.verify("token-123");
        assertThat(identity.sub()).isEqualTo("sub-1");
        assertThat(identity.email()).isEqualTo("a@b.com");
    }

    @Test
    void rejectsTokenForOtherAudience() {
        expectTokenInfo("""
                {"sub":"sub-1","aud":"other-app","exp":"%d"}
                """.formatted(Instant.now().plusSeconds(3600).getEpochSecond()));
        assertThatThrownBy(() -> service.verify("token-123")).isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void rejectsExpiredToken() {
        expectTokenInfo("""
                {"sub":"sub-1","aud":"%s","exp":"%d"}
                """.formatted(CLIENT_ID, Instant.now().minusSeconds(3600).getEpochSecond()));
        assertThatThrownBy(() -> service.verify("token-123")).isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void rejectsWhenProviderFails() {
        server.expect(requestTo("https://oauth2.googleapis.com/tokeninfo?id_token=token-123"))
                .andRespond(withServerError());
        assertThatThrownBy(() -> service.verify("token-123")).isInstanceOf(UnauthorizedException.class);
    }
}
