// WarehouseService: warehouse management.
package com.erp.inventory.service;

import com.erp.inventory.model.Warehouse;
import com.erp.inventory.repository.WarehouseRepository;
import com.erp.shared.exception.NotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class WarehouseService {

    private final WarehouseRepository warehouses;

    public WarehouseService(WarehouseRepository warehouses) {
        this.warehouses = warehouses;
    }

    public Warehouse create(String tenantId, String code, String name) {
        return warehouses.save(new Warehouse(tenantId, code, name));
    }

    public Warehouse get(String tenantId, String id) {
        return warehouses.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("warehouse not found"));
    }

    public List<Warehouse> list(String tenantId) {
        return warehouses.findByTenantId(tenantId);
    }
}
