// AuthControllerTest: HTTP contract of the login endpoints and shared error shape.
package com.erp.auth.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.erp.auth.dto.TokenResponse;
import com.erp.auth.service.AuthService;
import com.erp.shared.api.GlobalExceptionHandler;
import com.erp.shared.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AuthControllerTest {

    private AuthService auth;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        auth = mock(AuthService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(auth))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void loginReturnsSentFlag() throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"09123456789\"}"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).contains("\"sent\":true");
    }

    @Test
    void loginWithoutPhoneFailsValidationWithSharedShape() throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).contains("\"code\":\"VALIDATION_FAILED\"");
        assertThat(body).contains("phone");
    }

    @Test
    void verifyReturnsTokenPair() throws Exception {
        when(auth.completeSmsLogin(eq("0912"), eq("123456")))
                .thenReturn(new TokenResponse("access-1", "refresh-1", "Bearer", 900));
        String body = mockMvc.perform(post("/api/v1/auth/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"0912\",\"code\":\"123456\"}"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).contains("\"accessToken\":\"access-1\"");
        assertThat(body).contains("\"refreshToken\":\"refresh-1\"");
        assertThat(body).contains("\"expiresIn\":900");
    }

    @Test
    void invalidOtpMapsToBadRequestShape() throws Exception {
        doThrow(new BadRequestException("invalid OTP code"))
                .when(auth).completeSmsLogin(any(), any());
        String body = mockMvc.perform(post("/api/v1/auth/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"0912\",\"code\":\"000000\"}"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).contains("\"code\":\"BAD_REQUEST\"");
        assertThat(body).contains("invalid OTP code");
    }
}
