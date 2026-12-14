// RolesController: role administration scoped to the caller's tenant.
package com.erp.auth.api;

import com.erp.auth.dto.RoleCreate;
import com.erp.auth.dto.RoleView;
import com.erp.auth.service.RoleService;
import com.erp.shared.security.AuthContext;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/roles")
public class RolesController {

    private final RoleService roles;

    public RolesController(RoleService roles) {
        this.roles = roles;
    }

    @PostMapping
    public RoleView create(@RequestBody RoleCreate request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return roles.create(context.tenantId(), request);
    }

    @GetMapping
    public List<RoleView> list() {
        AuthContext context = AuthContext.current().orElseThrow();
        return roles.list(context.tenantId());
    }
}
