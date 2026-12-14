// OtpService: generates OTP codes and delivers them through the configured SMS provider.
package com.erp.auth.security;

import java.security.SecureRandom;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class OtpService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String DIGITS = "0123456789";

    private final OtpStore otpStore;
    private final com.erp.auth.sms.SmsSender smsSender;
    private final int codeLength;

    public OtpService(OtpStore otpStore,
                      com.erp.auth.sms.SmsSender smsSender,
                      @Value("${erp.otp.code-length:6}") int codeLength) {
        this.otpStore = otpStore;
        this.smsSender = smsSender;
        this.codeLength = codeLength;
    }

    public void issue(String phone) {
        String code = generate(codeLength);
        otpStore.store(phone, code);
        boolean sent = smsSender.sendOtp(phone, code);
        if (!sent) {
            throw new com.erp.shared.exception.BadRequestException("could not send OTP SMS, please retry");
        }
    }

    public void verify(String phone, String code) {
        otpStore.verify(phone, code);
    }

    private String generate(int length) {
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            builder.append(DIGITS.charAt(RANDOM.nextInt(DIGITS.length())));
        }
        return builder.toString();
    }
}
