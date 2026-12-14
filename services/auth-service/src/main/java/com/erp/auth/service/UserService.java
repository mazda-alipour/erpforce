// UserService: user management with tenant scoping enforced from the caller's token.
package com.erp.auth.service;

import com.erp.auth.dto.UserCreate;
import com.erp.auth.dto.UserView;
import com.erp.auth.mapper.UserMapper;
import com.erp.auth.model.Role;
import com.erp.auth.model.User;
import com.erp.auth.repository.RoleRepository;
import com.erp.auth.repository.UserRepository;
import com.erp.shared.exception.ForbiddenException;
import com.erp.shared.exception.NotFoundException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository users;
    private final RoleRepository roles;

    public UserService(UserRepository users, RoleRepository roles) {
        this.users = users;
        this.roles = roles;
    }

    public UserView create(UserCreate request, String callerTenantId) {
        if (!callerTenantId.equals(request.tenantId())) {
            throw new ForbiddenException("cannot create users in another tenant");
        }
        User user = new User(request.tenantId(), request.fullName());
        if (request.phone() != null && !request.phone().isBlank()) {
            users.findByPhone(request.phone()).ifPresent(existing -> {
                throw new com.erp.shared.exception.ConflictException("phone already registered");
            });
            user.linkPhone(request.phone());
        }
        if (request.email() != null && !request.email().isBlank()) {
            user.linkGoogle(null, request.email());
        }
        attachRoles(user, request.tenantId(), request.roles());
        return UserMapper.toView(users.save(user));
    }

    public UserView get(String userId, String callerTenantId) {
        User user = users.findById(userId).orElseThrow(() -> new NotFoundException("user not found"));
        requireSameTenant(user, callerTenantId);
        return UserMapper.toView(user);
    }

    public List<UserView> list(String callerTenantId) {
        return users.findByTenantId(callerTenantId).stream().map(UserMapper::toView).toList();
    }

    public User requireUser(String userId) {
        return users.findById(userId).orElseThrow(() -> new NotFoundException("user not found"));
    }

    private void attachRoles(User user, String tenantId, Set<String> roleNames) {
        Set<Role> resolved = new HashSet<>();
        if (roleNames != null) {
            for (String name : roleNames) {
                resolved.add(roles.findByTenantIdAndName(tenantId, name)
                        .orElseThrow(() -> new NotFoundException("role " + name + " not found in tenant")));
            }
        }
        user.setRoles(resolved);
    }

    private void requireSameTenant(User user, String callerTenantId) {
        if (!user.getTenantId().equals(callerTenantId)) {
            throw new ForbiddenException("user belongs to another tenant");
        }
    }
}
