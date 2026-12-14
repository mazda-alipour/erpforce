// ProductServiceTest: SKU uniqueness and lookups.
package com.erp.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.erp.inventory.model.Product;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.service.ProductService;
import com.erp.shared.exception.ConflictException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProductServiceTest {

    private ProductService service;
    private ProductRepository repository;

    @BeforeEach
    void setUp() {
        repository = org.mockito.Mockito.mock(ProductRepository.class);
        org.mockito.Mockito.when(repository.save(org.mockito.Mockito.any()))
                .thenAnswer(inv -> inv.getArgument(0));
        service = new ProductService(repository);
    }

    @Test
    void rejectsDuplicateSkuPerTenant() {
        org.mockito.Mockito.when(repository.findByTenantIdAndSku("tenant-1", "SKU-1"))
                .thenReturn(Optional.of(new Product("tenant-1", "SKU-1", "existing", null, null, null)));
        assertThatThrownBy(() -> service.create("tenant-1", "SKU-1", "new", null, null, null))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void sameSkuAllowedForOtherTenant() {
        org.mockito.Mockito.when(repository.findByTenantIdAndSku("tenant-2", "SKU-1"))
                .thenReturn(Optional.empty());
        Product product = service.create("tenant-2", "SKU-1", "new", null, null, null);
        assertThat(product.getTenantId()).isEqualTo("tenant-2");
    }
}
