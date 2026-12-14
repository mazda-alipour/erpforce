// RefreshRequest: rotating refresh token presented to get a new token pair.
package com.erp.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshRequest(@NotBlank String refreshToken) {
}
