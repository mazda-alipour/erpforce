// ProductService: product catalog with SKU uniqueness per tenant.
package com.erp.inventory.service;

import com.erp.inventory.model.Product;
import com.erp.inventory.repository.ProductRepository;
import com.erp.shared.exception.ConflictException;
import com.erp.shared.exception.NotFoundException;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ProductService {

    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    public Product create(String tenantId, String sku, String name, String barcode, String unit, BigDecimal salePrice) {
        products.findByTenantIdAndSku(tenantId, sku).ifPresent(existing -> {
            throw new ConflictException("sku already exists for this tenant");
        });
        return products.save(new Product(tenantId, sku, name, barcode, unit, salePrice));
    }

    public Product get(String tenantId, String id) {
        return products.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("product not found"));
    }

    public Product findBySku(String tenantId, String sku) {
        return products.findByTenantIdAndSku(tenantId, sku)
                .orElseThrow(() -> new NotFoundException("product with sku " + sku + " not found"));
    }

    public List<Product> list(String tenantId) {
        return products.findByTenantId(tenantId);
    }

    public Product setActive(String tenantId, String id, boolean active) {
        Product product = get(tenantId, id);
        product.setActive(active);
        return products.save(product);
    }
}
