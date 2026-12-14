// UserCreate: user creation request; at least one of phone or email is required.
package com.erp.auth.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.Set;

public record UserCreate(
        @NotBlank String tenantId,
        @NotBlank String fullName,
        String phone,
        String email,
        Set<String> roles
) {
}
