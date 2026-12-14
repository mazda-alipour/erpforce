// StockMoveRepository: persistence plus balance aggregation per product and warehouse.
package com.erp.inventory.repository;

import com.erp.inventory.model.StockMove;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockMoveRepository extends JpaRepository<StockMove, String> {

    @Query("select coalesce(sum(case when m.direction = 'IN' then m.quantity else -m.quantity end), 0) " +
            "from StockMove m where m.tenantId = :tenantId and m.productId = :productId " +
            "and (:warehouseId is null or m.warehouseId = :warehouseId)")
    Optional<java.math.BigDecimal> balance(@Param("tenantId") String tenantId,
                                           @Param("productId") String productId,
                                           @Param("warehouseId") String warehouseId);

    List<StockMove> findByTenantIdAndProductIdOrderByMovedAtDesc(String tenantId, String productId);
}
