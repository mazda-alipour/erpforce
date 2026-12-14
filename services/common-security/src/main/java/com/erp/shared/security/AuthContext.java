// AuthContext: thread-local holder of the authenticated caller populated by AuthFilter in every service.
package com.erp.shared.security;

import java.util.Optional;
import java.util.Set;

public record AuthContext(String userId, String tenantId, Set<String> roles, Set<String> permissions) {

    private static final ThreadLocal<AuthContext> HOLDER = new ThreadLocal<>();

    public static void set(AuthContext context) {
        HOLDER.set(context);
    }

    public static Optional<AuthContext> current() {
        return Optional.ofNullable(HOLDER.get());
    }

    public static void clear() {
        HOLDER.remove();
    }

    public boolean hasPermission(String permission) {
        return permissions.contains("*") || permissions.contains(permission);
    }
}
