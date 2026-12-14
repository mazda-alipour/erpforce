// StockServiceTest: movement rules, balance computation, transfers and stocktaking.
package com.erp.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.erp.inventory.model.Product;
import com.erp.inventory.model.Warehouse;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.StockMoveRepository;
import com.erp.inventory.repository.WarehouseRepository;
import com.erp.inventory.service.ProductService;
import com.erp.inventory.service.StockService;
import com.erp.inventory.service.WarehouseService;
import com.erp.shared.exception.BadRequestException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StockServiceTest {

    private StockService stock;
    private Product product;
    private Warehouse warehouse;
    private Warehouse otherWarehouse;

    @BeforeEach
    void setUp() {
        ProductRepository productRepo = org.mockito.Mockito.mock(ProductRepository.class);
        WarehouseRepository warehouseRepo = org.mockito.Mockito.mock(WarehouseRepository.class);
        StockMoveRepository moveRepo = org.mockito.Mockito.mock(StockMoveRepository.class);

        product = new Product("tenant-1", "SKU-1", "گوشی", "bar", "عدد", new BigDecimal("10000000"));
        warehouse = new Warehouse("tenant-1", "W1", "انبار مرکزی");
        otherWarehouse = new Warehouse("tenant-1", "W2", "انبار شعبه");

        Map<String, List<com.erp.inventory.model.StockMove>> moves = new ConcurrentHashMap<>();
        org.mockito.Mockito.when(moveRepo.save(org.mockito.Mockito.any())).thenAnswer(inv -> {
            com.erp.inventory.model.StockMove move = inv.getArgument(0);
            moves.computeIfAbsent(move.getProductId(), key -> new ArrayList<>()).add(move);
            return move;
        });
        org.mockito.Mockito.when(moveRepo.balance(org.mockito.Mockito.anyString(), org.mockito.Mockito.anyString(),
                        org.mockito.Mockito.isNull()))
                .thenAnswer(inv -> java.util.Optional.of(balance(moves.get((String) inv.getArgument(1)), null)));
        org.mockito.Mockito.when(moveRepo.balance(org.mockito.Mockito.anyString(), org.mockito.Mockito.anyString(),
                        org.mockito.Mockito.anyString()))
                .thenAnswer(inv -> java.util.Optional.of(balance(moves.get((String) inv.getArgument(1)),
                        (String) inv.getArgument(2))));
        org.mockito.Mockito.when(productRepo.findByTenantIdAndId(org.mockito.Mockito.anyString(),
                        org.mockito.Mockito.eq(product.getId())))
                .thenReturn(java.util.Optional.of(product));
        org.mockito.Mockito.when(warehouseRepo.findByTenantIdAndId(org.mockito.Mockito.anyString(),
                        org.mockito.Mockito.eq(warehouse.getId())))
                .thenReturn(java.util.Optional.of(warehouse));
        org.mockito.Mockito.when(warehouseRepo.findByTenantIdAndId(org.mockito.Mockito.anyString(),
                        org.mockito.Mockito.eq(otherWarehouse.getId())))
                .thenReturn(java.util.Optional.of(otherWarehouse));

        stock = new StockService(moveRepo, new ProductService(productRepo), new WarehouseService(warehouseRepo));
    }

    private BigDecimal balance(List<com.erp.inventory.model.StockMove> productMoves, String warehouseId) {
        if (productMoves == null) {
            return BigDecimal.ZERO;
        }
        return productMoves.stream()
                .filter(move -> warehouseId == null || move.getWarehouseId().equals(warehouseId))
                .map(move -> move.getDirection().equals("IN") ? move.getQuantity() : move.getQuantity().negate())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void moveInIncreasesBalance() {
        stock.moveIn("tenant-1", product.getId(), warehouse.getId(), new BigDecimal("10"), null, null);
        assertThat(stock.balance("tenant-1", product.getId(), warehouse.getId())).isEqualByComparingTo("10");
    }

    @Test
    void moveOutDecreasesBalanceAndRejectsNegativeStock() {
        stock.moveIn("tenant-1", product.getId(), warehouse.getId(), new BigDecimal("5"), null, null);
        stock.moveOut("tenant-1", product.getId(), warehouse.getId(), new BigDecimal("3"), null, null);
        assertThat(stock.balance("tenant-1", product.getId(), warehouse.getId())).isEqualByComparingTo("2");
        assertThatThrownBy(() -> stock.moveOut("tenant-1", product.getId(), warehouse.getId(),
                new BigDecimal("5"), null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("insufficient");
    }

    @Test
    void zeroQuantityIsRejected() {
        assertThatThrownBy(() -> stock.moveIn("tenant-1", product.getId(), warehouse.getId(),
                BigDecimal.ZERO, null, null))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void transferMovesBetweenWarehouses() {
        stock.moveIn("tenant-1", product.getId(), warehouse.getId(), new BigDecimal("10"), null, null);
        stock.transfer("tenant-1", product.getId(), warehouse.getId(), otherWarehouse.getId(),
                new BigDecimal("4"), "tr-1");
        assertThat(stock.balance("tenant-1", product.getId(), warehouse.getId())).isEqualByComparingTo("6");
        assertThat(stock.balance("tenant-1", product.getId(), otherWarehouse.getId())).isEqualByComparingTo("4");
    }

    @Test
    void transferToSameWarehouseIsRejected() {
        assertThatThrownBy(() -> stock.transfer("tenant-1", product.getId(), warehouse.getId(),
                warehouse.getId(), BigDecimal.ONE, null))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void stocktakingAdjustsToCountedQuantity() {
        stock.moveIn("tenant-1", product.getId(), warehouse.getId(), new BigDecimal("10"), null, null);
        stock.stocktake("tenant-1", product.getId(), warehouse.getId(), new BigDecimal("7"));
        assertThat(stock.balance("tenant-1", product.getId(), warehouse.getId())).isEqualByComparingTo("7");
    }
}
