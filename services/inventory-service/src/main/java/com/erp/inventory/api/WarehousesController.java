// WarehousesController: warehouse management endpoints.
package com.erp.inventory.api;

import com.erp.inventory.model.Warehouse;
import com.erp.inventory.service.WarehouseService;
import com.erp.shared.security.AuthContext;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/warehouses")
public class WarehousesController {

    private final WarehouseService warehouses;

    public WarehousesController(WarehouseService warehouses) {
        this.warehouses = warehouses;
    }

    public record WarehouseView(String id, String code, String name) {
        static WarehouseView of(Warehouse warehouse) {
            return new WarehouseView(warehouse.getId(), warehouse.getCode(), warehouse.getName());
        }
    }

    public record CreateRequest(String code, String name) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WarehouseView create(@RequestBody CreateRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return WarehouseView.of(warehouses.create(context.tenantId(), request.code(), request.name()));
    }

    @GetMapping
    public List<WarehouseView> list() {
        AuthContext context = AuthContext.current().orElseThrow();
        return warehouses.list(context.tenantId()).stream().map(WarehouseView::of).toList();
    }
}
