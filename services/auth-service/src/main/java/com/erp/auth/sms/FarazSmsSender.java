// FarazSmsSender: OTP delivery through farazsms.com in simple or pattern mode as configured.
package com.erp.auth.sms;

import com.erp.shared.sms.FarazSmsClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class FarazSmsSender implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(FarazSmsSender.class);

    private final FarazSmsClient client;
    private final String mode;
    private final String templateId;

    public FarazSmsSender(FarazSmsClient client,
                          @Value("${erp.sms.otp-mode:simple}") String mode,
                          @Value("${erp.sms.otp-template-id:}") String templateId) {
        this.client = client;
        this.mode = mode;
        this.templateId = templateId;
    }

    @Override
    public boolean sendOtp(String phone, String code) {
        boolean sent = mode.equals("pattern")
                ? client.sendOtpPattern(phone, code, templateId)
                : client.sendOtpSimple(phone, code);
        if (!sent) {
            log.error("OTP SMS failed for phone={} mode={}", phone, mode);
        }
        return sent;
    }
}
