// StockController: stock movements, balances and stocktaking.
package com.erp.inventory.api;

import com.erp.inventory.model.StockMove;
import com.erp.inventory.service.StockService;
import com.erp.shared.security.AuthContext;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/stock")
public class StockController {

    private final StockService stock;

    public StockController(StockService stock) {
        this.stock = stock;
    }

    public record MoveRequest(String productId, String warehouseId, BigDecimal quantity,
                              String referenceType, String referenceId) {
    }

    public record TransferRequest(String productId, String fromWarehouseId, String toWarehouseId,
                                  BigDecimal quantity, String referenceId) {
    }

    public record StocktakeRequest(String productId, String warehouseId, BigDecimal counted) {
    }

    @PostMapping("/in")
    public Map<String, Object> moveIn(@RequestBody MoveRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        StockMove move = stock.moveIn(context.tenantId(), request.productId(), request.warehouseId(),
                request.quantity(), request.referenceType(), request.referenceId());
        return Map.of("id", move.getId(), "direction", move.getDirection());
    }

    @PostMapping("/out")
    public Map<String, Object> moveOut(@RequestBody MoveRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        StockMove move = stock.moveOut(context.tenantId(), request.productId(), request.warehouseId(),
                request.quantity(), request.referenceType(), request.referenceId());
        return Map.of("id", move.getId(), "direction", move.getDirection());
    }

    @PostMapping("/transfer")
    public Map<String, Object> transfer(@RequestBody TransferRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        List<StockMove> moves = stock.transfer(context.tenantId(), request.productId(), request.fromWarehouseId(),
                request.toWarehouseId(), request.quantity(), request.referenceId());
        return Map.of("moves", moves.stream().map(StockMove::getId).toList());
    }

    @GetMapping("/levels")
    public Map<String, BigDecimal> level(@RequestParam String productId,
                                         @RequestParam(required = false) String warehouseId) {
        AuthContext context = AuthContext.current().orElseThrow();
        return Map.of("balance", stock.balance(context.tenantId(), productId, warehouseId));
    }

    @PostMapping("/stocktaking")
    public Map<String, Object> stocktake(@RequestBody StocktakeRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        List<StockMove> adjustments = stock.stocktake(context.tenantId(), request.productId(),
                request.warehouseId(), request.counted());
        return Map.of("adjustments", adjustments.size());
    }
}
