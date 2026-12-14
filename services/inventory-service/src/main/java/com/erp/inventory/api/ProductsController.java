// ProductsController: product catalog endpoints plus the import row sink.
package com.erp.inventory.api;

import com.erp.inventory.model.Product;
import com.erp.inventory.service.ProductService;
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
@RequestMapping("/api/v1/products")
public class ProductsController {

    private final ProductService products;

    public ProductsController(ProductService products) {
        this.products = products;
    }

    public record ProductView(String id, String sku, String name, String barcode, String unit,
                              BigDecimal salePrice, boolean active) {
        static ProductView of(Product product) {
            return new ProductView(product.getId(), product.getSku(), product.getName(), product.getBarcode(),
                    product.getUnit(), product.getSalePrice(), product.isActive());
        }
    }

    public record CreateRequest(String sku, String name, String barcode, String unit, BigDecimal salePrice) {
    }

    public record ImportRowRequest(String sku, String name, String barcode, String unit, BigDecimal salePrice) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductView create(@RequestBody CreateRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return ProductView.of(products.create(context.tenantId(), request.sku(), request.name(),
                request.barcode(), request.unit(), request.salePrice()));
    }

    @GetMapping
    public List<ProductView> list() {
        AuthContext context = AuthContext.current().orElseThrow();
        return products.list(context.tenantId()).stream().map(ProductView::of).toList();
    }

    @GetMapping("/{id}")
    public ProductView get(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return ProductView.of(products.get(context.tenantId(), id));
    }

    @PostMapping("/import-row")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductView importRow(@RequestBody ImportRowRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        Product existing = products.list(context.tenantId()).stream()
                .filter(product -> product.getSku().equals(request.sku()))
                .findFirst()
                .orElse(null);
        if (existing != null) {
            return ProductView.of(existing);
        }
        return ProductView.of(products.create(context.tenantId(), request.sku(), request.name(),
                request.barcode(), request.unit(), request.salePrice()));
    }
}
