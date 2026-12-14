// QuotationServiceTest: quotation lifecycle and totals.
package com.erp.trade;

import static org.assertj.core.api.Assertions.assertThat;

import com.erp.trade.model.Quotation;
import com.erp.trade.model.QuotationLine;
import com.erp.trade.repository.QuotationRepository;
import com.erp.trade.service.QuotationService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QuotationServiceTest {

    private QuotationService service;
    private Quotation quotation;

    @BeforeEach
    void setUp() {
        QuotationRepository repository = org.mockito.Mockito.mock(QuotationRepository.class);
        org.mockito.Mockito.when(repository.save(org.mockito.Mockito.any()))
                .thenAnswer(inv -> inv.getArgument(0));
        org.mockito.Mockito.when(repository.findFirstByTenantIdOrderByNumberDesc(org.mockito.Mockito.anyString()))
                .thenReturn(Optional.empty());
        service = new QuotationService(repository);
        quotation = service.create("tenant-1", "فروشگاه الف", LocalDate.of(2025, 4, 1),
                List.of(new QuotationLine("SKU-1", "گوشی", new BigDecimal("3"), new BigDecimal("9000000"))));
        org.mockito.Mockito.when(repository.findByTenantIdAndId("tenant-1", quotation.getId()))
                .thenReturn(Optional.of(quotation));
    }

    @Test
    void quotationTotalSumsLines() {
        assertThat(quotation.total()).isEqualByComparingTo("27000000");
        assertThat(quotation.getNumber()).isEqualTo(1);
    }

    @Test
    void lifecycleTransitionsWork() {
        assertThat(service.send("tenant-1", quotation.getId()).getStatus()).isEqualTo("SENT");
        assertThat(service.accept("tenant-1", quotation.getId()).getStatus()).isEqualTo("ACCEPTED");
    }

    @Test
    void rejectPathWorks() {
        assertThat(service.reject("tenant-1", quotation.getId()).getStatus()).isEqualTo("REJECTED");
    }
}
