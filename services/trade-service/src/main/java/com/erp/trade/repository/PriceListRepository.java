// PriceListRepository: persistence for price lists and items.
package com.erp.trade.repository;

import com.erp.trade.model.PriceList;
import com.erp.trade.model.PriceListItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PriceListRepository extends JpaRepository<PriceList, String> {

    List<PriceList> findByTenantId(String tenantId);

    Optional<PriceList> findByTenantIdAndId(String tenantId, String id);

    interface ItemRepository extends JpaRepository<PriceListItem, String> {

        List<PriceListItem> findByPriceListId(String priceListId);

        java.util.Optional<PriceListItem> findByPriceListIdAndSku(String priceListId, String sku);
    }
}
