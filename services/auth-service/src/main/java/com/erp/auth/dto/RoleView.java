// RoleView: role representation returned by the API.
package com.erp.auth.dto;

import java.util.Set;

public record RoleView(String id, String tenantId, String name, Set<String> permissions) {
}
