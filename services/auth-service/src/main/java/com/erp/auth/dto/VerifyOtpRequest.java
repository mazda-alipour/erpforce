// VerifyOtpRequest: phone plus OTP code to finish SMS login.
package com.erp.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record VerifyOtpRequest(@NotBlank String phone, @NotBlank String code) {
}
