// Tenant DTOs: create request and view.
package com.erp.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record TenantCreate(@NotBlank String name) {
}
