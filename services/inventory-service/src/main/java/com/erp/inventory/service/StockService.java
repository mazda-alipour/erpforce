// StockService: stock in/out/transfer, balances and stocktaking adjustments.
package com.erp.inventory.service;

import com.erp.inventory.model.StockMove;
import com.erp.inventory.repository.StockMoveRepository;
import com.erp.shared.exception.BadRequestException;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class StockService {

    private final StockMoveRepository moves;
    private final ProductService products;
    private final WarehouseService warehouses;

    public StockService(StockMoveRepository moves, ProductService products, WarehouseService warehouses) {
        this.moves = moves;
        this.products = products;
        this.warehouses = warehouses;
    }

    public StockMove moveIn(String tenantId, String productId, String warehouseId, BigDecimal quantity,
                            String referenceType, String referenceId) {
        validate(tenantId, productId, warehouseId, quantity);
        return moves.save(new StockMove(tenantId, productId, warehouseId, "IN", quantity, referenceType, referenceId));
    }

    public StockMove moveOut(String tenantId, String productId, String warehouseId, BigDecimal quantity,
                             String referenceType, String referenceId) {
        validate(tenantId, productId, warehouseId, quantity);
        BigDecimal balance = balance(tenantId, productId, warehouseId);
        if (balance.compareTo(quantity) < 0) {
            throw new BadRequestException("insufficient stock: available " + balance + ", requested " + quantity);
        }
        return moves.save(new StockMove(tenantId, productId, warehouseId, "OUT", quantity, referenceType, referenceId));
    }

    public List<StockMove> transfer(String tenantId, String productId, String fromWarehouseId, String toWarehouseId,
                                    BigDecimal quantity, String referenceId) {
        if (fromWarehouseId.equals(toWarehouseId)) {
            throw new BadRequestException("source and target warehouse must differ");
        }
        StockMove out = moveOut(tenantId, productId, fromWarehouseId, quantity, "TRANSFER", referenceId);
        StockMove in = moveIn(tenantId, productId, toWarehouseId, quantity, "TRANSFER", referenceId);
        return List.of(out, in);
    }

    public BigDecimal balance(String tenantId, String productId, String warehouseId) {
        products.get(tenantId, productId);
        if (warehouseId != null) {
            warehouses.get(tenantId, warehouseId);
        }
        return moves.balance(tenantId, productId, warehouseId).orElse(BigDecimal.ZERO);
    }

    public List<StockMove> stocktake(String tenantId, String productId, String warehouseId, BigDecimal counted) {
        BigDecimal current = balance(tenantId, productId, warehouseId);
        BigDecimal diff = counted.subtract(current);
        if (diff.compareTo(BigDecimal.ZERO) == 0) {
            return List.of();
        }
        String referenceType = "STOCKTAKING";
        StockMove adjustment = diff.compareTo(BigDecimal.ZERO) > 0
                ? moveIn(tenantId, productId, warehouseId, diff, referenceType, null)
                : moveOut(tenantId, productId, warehouseId, diff.abs(), referenceType, null);
        return List.of(adjustment);
    }

    public List<StockMove> history(String tenantId, String productId) {
        products.get(tenantId, productId);
        return moves.findByTenantIdAndProductIdOrderByMovedAtDesc(tenantId, productId);
    }

    private void validate(String tenantId, String productId, String warehouseId, BigDecimal quantity) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("quantity must be positive");
        }
        products.get(tenantId, productId);
        warehouses.get(tenantId, warehouseId);
    }
}
