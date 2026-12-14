// TenantsController: platform tenant administration.
package com.erp.auth.api;

import com.erp.auth.dto.TenantCreate;
import com.erp.auth.dto.TenantView;
import com.erp.auth.service.TenantService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants")
public class TenantsController {

    private final TenantService tenants;

    public TenantsController(TenantService tenants) {
        this.tenants = tenants;
    }

    @PostMapping
    public TenantView create(@RequestBody TenantCreate request) {
        return tenants.create(request);
    }

    @GetMapping("/{id}")
    public TenantView get(@PathVariable String id) {
        return tenants.get(id);
    }
}
