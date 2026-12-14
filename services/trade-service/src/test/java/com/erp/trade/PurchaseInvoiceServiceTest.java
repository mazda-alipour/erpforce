// PurchaseInvoiceServiceTest: confirmation posts stock-in and purchase journal.
package com.erp.trade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.erp.trade.client.AccountClient;
import com.erp.trade.client.InventoryClient;
import com.erp.trade.model.PurchaseInvoice;
import com.erp.trade.model.PurchaseInvoiceLine;
import com.erp.trade.repository.PurchaseInvoiceRepository;
import com.erp.trade.repository.SupplierRepository;
import com.erp.trade.service.PartyService;
import com.erp.trade.service.PurchaseInvoiceService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class PurchaseInvoiceServiceTest {

    private PurchaseInvoiceService service;
    private PurchaseInvoiceRepository invoices;
    private MockRestServiceServer server;
    private com.erp.trade.model.Supplier supplier;
    private PurchaseInvoice invoice;

    @BeforeEach
    void setUp() {
        invoices = org.mockito.Mockito.mock(PurchaseInvoiceRepository.class);
        SupplierRepository supplierRepo = org.mockito.Mockito.mock(SupplierRepository.class);
        org.mockito.Mockito.when(invoices.save(org.mockito.Mockito.any()))
                .thenAnswer(inv -> inv.getArgument(0));
        org.mockito.Mockito.when(invoices.findFirstByTenantIdOrderByNumberDesc(org.mockito.Mockito.anyString()))
                .thenReturn(Optional.empty());
        supplier = new com.erp.trade.model.Supplier("tenant-1", "تامین‌کننده ب", "0913", null, null, null);
        org.mockito.Mockito.when(supplierRepo.findByTenantIdAndId("tenant-1", supplier.getId()))
                .thenReturn(Optional.of(supplier));
        RestTemplate restTemplate = new RestTemplate();
        server = MockRestServiceServer.bindTo(restTemplate).build();
        service = new PurchaseInvoiceService(invoices,
                new AccountClient(restTemplate, "http://accounting", "svc-token"),
                new InventoryClient(restTemplate, "http://inventory", "svc-token"),
                new PartyService(org.mockito.Mockito.mock(com.erp.trade.repository.CustomerRepository.class),
                        supplierRepo));
        invoice = service.create("tenant-1", supplier.getId(), LocalDate.of(2025, 4, 2), BigDecimal.ZERO,
                "wh-1", List.of(new PurchaseInvoiceLine("p-2", "SKU-2", "هدفون",
                        new BigDecimal("5"), new BigDecimal("200000"))));
        org.mockito.Mockito.when(invoices.findByTenantIdAndId("tenant-1", invoice.getId()))
                .thenReturn(Optional.of(invoice));
    }

    @Test
    void confirmCallsStockInThenAccounting() {
        server.expect(requestTo("http://inventory/api/v1/stock/in"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.quantity").value(5))
                .andRespond(withSuccess("{\"id\":\"m2\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://accounting/api/v1/accounting/invoices"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.invoiceType").value("PURCHASE"))
                .andRespond(withSuccess("{\"id\":\"je-2\"}", MediaType.APPLICATION_JSON));
        PurchaseInvoice confirmed = service.confirm("tenant-1", "fy-1", invoice.getId());
        assertThat(confirmed.getStatus()).isEqualTo("CONFIRMED");
        server.verify();
    }
}
