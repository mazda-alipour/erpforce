// LoginRequest: phone number to start SMS OTP login.
package com.erp.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String phone) {
}
