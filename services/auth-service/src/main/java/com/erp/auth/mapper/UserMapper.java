// UserMapper: converts user entities to API views.
package com.erp.auth.mapper;

import com.erp.auth.dto.UserView;
import com.erp.auth.model.User;
import java.util.stream.Collectors;

public final class UserMapper {

    private UserMapper() {
    }

    public static UserView toView(User user) {
        return new UserView(
                user.getId(),
                user.getTenantId(),
                user.getPhone(),
                user.getEmail(),
                user.getFullName(),
                user.getStatus(),
                user.getRoles().stream().map(role -> role.getName()).collect(Collectors.toSet()),
                user.getCreatedAt()
        );
    }
}
