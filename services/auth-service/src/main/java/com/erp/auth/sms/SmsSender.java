// SmsSender: abstraction over SMS providers for OTP delivery.
package com.erp.auth.sms;

public interface SmsSender {

    boolean sendOtp(String phone, String code);
}
