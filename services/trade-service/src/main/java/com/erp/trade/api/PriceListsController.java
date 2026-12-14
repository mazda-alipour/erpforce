// PriceListsController: price list management.
package com.erp.trade.api;

import com.erp.trade.model.PriceList;
import com.erp.trade.model.PriceListItem;
import com.erp.trade.service.PriceListService;
import com.erp.shared.security.AuthContext;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/price-lists")
public class PriceListsController {

    private final PriceListService priceLists;

    public PriceListsController(PriceListService priceLists) {
        this.priceLists = priceLists;
    }

    public record CreateRequest(String name) {
    }

    public record PriceRequest(String sku, BigDecimal price) {
    }

    public record PriceListView(String id, String name) {
        static PriceListView of(PriceList list) {
            return new PriceListView(list.getId(), list.getName());
        }
    }

    public record ItemView(String sku, BigDecimal price) {
        static ItemView of(PriceListItem item) {
            return new ItemView(item.getSku(), item.getPrice());
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PriceListView create(@RequestBody CreateRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return PriceListView.of(priceLists.create(context.tenantId(), request.name()));
    }

    @PostMapping("/{id}/prices")
    public ItemView setPrice(@PathVariable String id, @RequestBody PriceRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return ItemView.of(priceLists.setPrice(context.tenantId(), id, request.sku(), request.price()));
    }

    @GetMapping("/{id}/prices")
    public List<ItemView> prices(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return priceLists.items(context.tenantId(), id).stream().map(ItemView::of).toList();
    }

    @GetMapping
    public List<PriceListView> list() {
        AuthContext context = AuthContext.current().orElseThrow();
        return priceLists.list(context.tenantId()).stream().map(PriceListView::of).toList();
    }
}
