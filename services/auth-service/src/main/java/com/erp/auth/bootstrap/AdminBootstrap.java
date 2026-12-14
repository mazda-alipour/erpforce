// AdminBootstrap: ensures the default tenant, base roles and the configured admin account exist.
package com.erp.auth.bootstrap;

import com.erp.auth.model.Role;
import com.erp.auth.model.User;
import com.erp.auth.repository.UserRepository;
import com.erp.auth.service.RoleService;
import com.erp.auth.service.TenantService;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final TenantService tenants;
    private final RoleService roles;
    private final UserRepository users;

    @Value("${erp.bootstrap.admin-phone:}")
    private String adminPhone;

    public AdminBootstrap(TenantService tenants, RoleService roles, UserRepository users) {
        this.tenants = tenants;
        this.roles = roles;
        this.users = users;
    }

    @Override
    public void run(ApplicationArguments args) {
        var tenant = tenants.ensureDefault();
        roles.ensureRole(tenant.getId(), "admin", Set.of("*"));
        roles.ensureRole(tenant.getId(), "user", Set.of());
        if (adminPhone != null && !adminPhone.isBlank() && users.findByPhone(adminPhone).isEmpty()) {
            User admin = new User(tenant.getId(), "platform admin");
            admin.linkPhone(adminPhone);
            Role adminRole = roles.ensureRole(tenant.getId(), "admin", Set.of("*"));
            admin.setRoles(Set.of(adminRole));
            users.save(admin);
            log.info("bootstrap admin created for phone={}", adminPhone);
        }
    }
}
