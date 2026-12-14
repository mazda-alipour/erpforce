// RoleService: tenant-scoped role management.
package com.erp.auth.service;

import com.erp.auth.dto.RoleCreate;
import com.erp.auth.dto.RoleView;
import com.erp.auth.mapper.RoleMapper;
import com.erp.auth.model.Role;
import com.erp.auth.repository.RoleRepository;
import com.erp.shared.exception.ConflictException;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class RoleService {

    private final RoleRepository roles;

    public RoleService(RoleRepository roles) {
        this.roles = roles;
    }

    public RoleView create(String tenantId, RoleCreate request) {
        roles.findByTenantIdAndName(tenantId, request.name()).ifPresent(existing -> {
            throw new ConflictException("role already exists in tenant");
        });
        Role role = new Role(tenantId, request.name(),
                request.permissions() == null ? Set.of() : request.permissions());
        return RoleMapper.toView(roles.save(role));
    }

    public Role ensureRole(String tenantId, String name, Set<String> permissions) {
        return roles.findByTenantIdAndName(tenantId, name)
                .orElseGet(() -> roles.save(new Role(tenantId, name, permissions)));
    }

    public java.util.List<RoleView> list(String tenantId) {
        return roles.findByTenantId(tenantId).stream().map(RoleMapper::toView).toList();
    }
}
