// RoleCreate: role creation request with its permission set.
package com.erp.auth.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.Set;

public record RoleCreate(@NotBlank String name, Set<String> permissions) {
}
