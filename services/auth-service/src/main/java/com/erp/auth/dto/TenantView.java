// TenantView: tenant representation returned by the API.
package com.erp.auth.dto;

import java.time.Instant;

public record TenantView(String id, String name, String status, Instant createdAt) {
}
