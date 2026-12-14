// GoogleLoginRequest: Google identity credential (id token) to log in or sign up.
package com.erp.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record GoogleLoginRequest(@NotBlank String idToken) {
}
