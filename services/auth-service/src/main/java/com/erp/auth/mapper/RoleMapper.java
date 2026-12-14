// RoleMapper: converts role entities to API views.
package com.erp.auth.mapper;

import com.erp.auth.dto.RoleView;
import com.erp.auth.model.Role;

public final class RoleMapper {

    private RoleMapper() {
    }

    public static RoleView toView(Role role) {
        return new RoleView(role.getId(), role.getTenantId(), role.getName(), role.getPermissions());
    }
}
