// OtpServiceTest: OTP issuing contract including SMS delivery failure handling.
package com.erp.auth.security;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.erp.shared.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OtpServiceTest {

    private OtpStore otpStore;
    private com.erp.auth.sms.SmsSender smsSender;
    private OtpService service;

    @BeforeEach
    void setUp() {
        otpStore = mock(OtpStore.class);
        smsSender = mock(com.erp.auth.sms.SmsSender.class);
        service = new OtpService(otpStore, smsSender, 6);
    }

    @Test
    void issueStoresRandomCodeAndSendsIt() {
        when(smsSender.sendOtp(anyString(), anyString())).thenReturn(true);
        assertThatCode(() -> service.issue("0912")).doesNotThrowAnyException();
        verify(otpStore).store(anyString(), anyString());
    }

    @Test
    void issueFailsWhenSmsProviderRejects() {
        when(smsSender.sendOtp(anyString(), anyString())).thenReturn(false);
        assertThatThrownBy(() -> service.issue("0912")).isInstanceOf(BadRequestException.class);
    }

    @Test
    void generatedCodeHasConfiguredLength() {
        when(smsSender.sendOtp(anyString(), anyString())).thenAnswer(invocation -> {
            String code = invocation.getArgument(1);
            return code.length() == 6;
        });
        assertThatCode(() -> service.issue("0912")).doesNotThrowAnyException();
    }

    @Test
    void verifyDelegatesToStore() {
        assertThatCode(() -> service.verify("0912", "123456")).doesNotThrowAnyException();
        verify(otpStore).verify("0912", "123456");
    }
}
