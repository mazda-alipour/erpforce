// FarazSmsSenderTest: mode selection and delegation to the shared SMS client.
package com.erp.auth.sms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.erp.shared.sms.FarazSmsClient;
import org.junit.jupiter.api.Test;

class FarazSmsSenderTest {

    @Test
    void simpleModeDelegatesToSimpleSend() {
        FarazSmsClient client = mock(FarazSmsClient.class);
        when(client.sendOtpSimple("0912", "123456")).thenReturn(true);
        FarazSmsSender sender = new FarazSmsSender(client, "simple", "");
        assertThat(sender.sendOtp("0912", "123456")).isTrue();
        verify(client).sendOtpSimple("0912", "123456");
    }

    @Test
    void patternModeDelegatesToPatternSendWithTemplate() {
        FarazSmsClient client = mock(FarazSmsClient.class);
        when(client.sendOtpPattern("0912", "123456", "tpl-1")).thenReturn(true);
        FarazSmsSender sender = new FarazSmsSender(client, "pattern", "tpl-1");
        assertThat(sender.sendOtp("0912", "123456")).isTrue();
        verify(client).sendOtpPattern("0912", "123456", "tpl-1");
    }

    @Test
    void senderReportsFailureWhenClientFails() {
        FarazSmsClient client = mock(FarazSmsClient.class);
        when(client.sendOtpSimple("0912", "123456")).thenReturn(false);
        FarazSmsSender sender = new FarazSmsSender(client, "simple", "");
        assertThat(sender.sendOtp("0912", "123456")).isFalse();
    }
}
