// PriceListService: named price books per tenant.
package com.erp.trade.service;

import com.erp.trade.model.PriceList;
import com.erp.trade.model.PriceListItem;
import com.erp.trade.repository.PriceListRepository;
import com.erp.shared.exception.NotFoundException;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PriceListService {

    private final PriceListRepository lists;
    private final PriceListRepository.ItemRepository items;

    public PriceListService(PriceListRepository lists, PriceListRepository.ItemRepository items) {
        this.lists = lists;
        this.items = items;
    }

    public PriceList create(String tenantId, String name) {
        return lists.save(new PriceList(tenantId, name));
    }

    public PriceListItem setPrice(String tenantId, String priceListId, String sku, BigDecimal price) {
        require(tenantId, priceListId);
        return items.findByPriceListIdAndSku(priceListId, sku)
                .map(existing -> new PriceListItem(priceListId, sku, price))
                .orElseGet(() -> new PriceListItem(priceListId, sku, price));
    }

    public List<PriceListItem> items(String tenantId, String priceListId) {
        require(tenantId, priceListId);
        return items.findByPriceListId(priceListId);
    }

    public List<PriceList> list(String tenantId) {
        return lists.findByTenantId(tenantId);
    }

    private PriceList require(String tenantId, String id) {
        return lists.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("price list not found"));
    }
}
