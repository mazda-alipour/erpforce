// TenantMapper: converts tenant entities to API views.
package com.erp.auth.mapper;

import com.erp.auth.dto.TenantView;
import com.erp.auth.model.Tenant;

public final class TenantMapper {

    private TenantMapper() {
    }

    public static TenantView toView(Tenant tenant) {
        return new TenantView(tenant.getId(), tenant.getName(), tenant.getStatus(), tenant.getCreatedAt());
    }
}
