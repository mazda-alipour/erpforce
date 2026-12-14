// SalesInvoiceServiceTest: confirmation triggers stock-out and accounting calls, failures are recorded.
package com.erp.trade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.erp.trade.client.AccountClient;
import com.erp.trade.client.InventoryClient;
import com.erp.trade.model.SalesInvoice;
import com.erp.trade.model.SalesInvoiceLine;
import com.erp.trade.repository.CustomerRepository;
import com.erp.trade.repository.SalesInvoiceRepository;
import com.erp.trade.service.PartyService;
import com.erp.trade.service.SalesInvoiceService;
import com.erp.shared.exception.BadRequestException;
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

class SalesInvoiceServiceTest {

    private SalesInvoiceService service;
    private SalesInvoiceRepository invoices;
    private MockRestServiceServer server;
    private com.erp.trade.model.Customer customer;
    private SalesInvoice invoice;

    @BeforeEach
    void setUp() {
        invoices = org.mockito.Mockito.mock(SalesInvoiceRepository.class);
        CustomerRepository customerRepo = org.mockito.Mockito.mock(CustomerRepository.class);
        org.mockito.Mockito.when(invoices.save(org.mockito.Mockito.any()))
                .thenAnswer(inv -> inv.getArgument(0));
        org.mockito.Mockito.when(invoices.findFirstByTenantIdOrderByNumberDesc(org.mockito.Mockito.anyString()))
                .thenReturn(Optional.empty());
        customer = new com.erp.trade.model.Customer("tenant-1", "فروشگاه الف", "0912", null, null, null);
        org.mockito.Mockito.when(customerRepo.findByTenantIdAndId("tenant-1", customer.getId()))
                .thenReturn(Optional.of(customer));
        RestTemplate restTemplate = new RestTemplate();
        server = MockRestServiceServer.bindTo(restTemplate).build();
        PartyService parties = new PartyService(customerRepo,
                org.mockito.Mockito.mock(com.erp.trade.repository.SupplierRepository.class));
        service = new SalesInvoiceService(invoices,
                new AccountClient(restTemplate, "http://accounting", "svc-token"),
                new InventoryClient(restTemplate, "http://inventory", "svc-token"),
                parties);
        invoice = service.create("tenant-1", customer.getId(), LocalDate.of(2025, 4, 1), new BigDecimal("90000"),
                "wh-1", List.of(new SalesInvoiceLine("p-1", "SKU-1", "گوشی",
                        new BigDecimal("2"), new BigDecimal("10000000"))));
        org.mockito.Mockito.when(invoices.findByTenantIdAndId("tenant-1", invoice.getId()))
                .thenReturn(Optional.of(invoice));
    }

    @Test
    void confirmCallsStockOutThenAccounting() {
        server.expect(requestTo("http://inventory/api/v1/stock/out"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.quantity").value(2))
                .andRespond(withSuccess("{\"id\":\"m1\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://accounting/api/v1/accounting/invoices"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.invoiceType").value("SALES"))
                .andExpect(jsonPath("$.subtotal").value(20000000))
                .andRespond(withSuccess("{\"id\":\"je-1\"}", MediaType.APPLICATION_JSON));
        SalesInvoice confirmed = service.confirm("tenant-1", "fy-1", invoice.getId());
        assertThat(confirmed.getStatus()).isEqualTo("CONFIRMED");
        assertThat(confirmed.getEffectsStatus()).isEqualTo("DONE");
        server.verify();
    }

    @Test
    void failingStockEffectMarksInvoiceAndThrows() {
        server.expect(requestTo("http://inventory/api/v1/stock/out"))
                .andRespond(org.springframework.test.web.client.response.MockRestResponseCreators
                        .withServerError());
        assertThatThrownBy(() -> service.confirm("tenant-1", "fy-1", invoice.getId()))
                .isInstanceOf(BadRequestException.class);
        assertThat(invoice.getEffectsStatus()).isEqualTo("FAILED");
        assertThat(invoice.getEffectsError()).isNotBlank();
        assertThat(invoice.getStatus()).isEqualTo("DRAFT");
    }

    @Test
    void confirmingTwiceIsRejected() {
        invoice.confirm();
        assertThatThrownBy(() -> service.confirm("tenant-1", "fy-1", invoice.getId()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already confirmed");
    }
}
