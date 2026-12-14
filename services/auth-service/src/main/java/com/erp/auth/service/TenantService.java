// TenantService: tenant lifecycle for the platform.
package com.erp.auth.service;

import com.erp.auth.dto.TenantCreate;
import com.erp.auth.dto.TenantView;
import com.erp.auth.mapper.TenantMapper;
import com.erp.auth.model.Tenant;
import com.erp.auth.repository.TenantRepository;
import com.erp.shared.exception.ConflictException;
import com.erp.shared.exception.NotFoundException;
import org.springframework.stereotype.Service;

@Service
public class TenantService {

    private final TenantRepository tenants;

    public TenantService(TenantRepository tenants) {
        this.tenants = tenants;
    }

    public TenantView create(TenantCreate request) {
        tenants.findByName(request.name()).ifPresent(existing -> {
            throw new ConflictException("tenant name already exists");
        });
        return TenantMapper.toView(tenants.save(new Tenant(request.name())));
    }

    public TenantView get(String id) {
        return tenants.findById(id).map(TenantMapper::toView)
                .orElseThrow(() -> new NotFoundException("tenant " + id + " not found"));
    }

    public Tenant ensureDefault() {
        return tenants.findByName("default").orElseGet(() -> tenants.save(new Tenant("default")));
    }
}
