// UserView: user representation returned by the API.
package com.erp.auth.dto;

import java.time.Instant;
import java.util.Set;

public record UserView(
        String id,
        String tenantId,
        String phone,
        String email,
        String fullName,
        String status,
        Set<String> roles,
        Instant createdAt
) {
}
