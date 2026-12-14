// FiscalYearServiceTest: overlap protection and closing.
package com.erp.accounting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.erp.accounting.model.FiscalYear;
import com.erp.accounting.repository.FiscalYearRepository;
import com.erp.accounting.service.FiscalYearService;
import com.erp.shared.exception.BadRequestException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FiscalYearServiceTest {

    private FiscalYearRepository repository;
    private FiscalYearService service;

    @BeforeEach
    void setUp() {
        repository = org.mockito.Mockito.mock(FiscalYearRepository.class);
        org.mockito.Mockito.when(repository.save(org.mockito.Mockito.any()))
                .thenAnswer(inv -> inv.getArgument(0));
        service = new FiscalYearService(repository);
    }

    @Test
    void createsFiscalYearWithUniqueRange() {
        org.mockito.Mockito.when(repository.findByTenantIdOrderByStartDateDesc(AccountingTestSupport.TENANT))
                .thenReturn(List.of());
        FiscalYear year = service.create(AccountingTestSupport.TENANT, "1404",
                LocalDate.of(2025, 3, 21), LocalDate.of(2026, 3, 20));
        assertThat(year.getStatus()).isEqualTo("OPEN");
    }

    @Test
    void rejectsOverlappingFiscalYear() {
        FiscalYear existing = new FiscalYear(AccountingTestSupport.TENANT, "1404",
                LocalDate.of(2025, 3, 21), LocalDate.of(2026, 3, 20));
        org.mockito.Mockito.when(repository.findByTenantIdOrderByStartDateDesc(AccountingTestSupport.TENANT))
                .thenReturn(List.of(existing));
        assertThatThrownBy(() -> service.create(AccountingTestSupport.TENANT, "1405",
                LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void closesFiscalYear() {
        FiscalYear existing = new FiscalYear(AccountingTestSupport.TENANT, "1404",
                LocalDate.of(2025, 3, 21), LocalDate.of(2026, 3, 20));
        org.mockito.Mockito.when(repository.findById(existing.getId())).thenReturn(Optional.of(existing));
        FiscalYear closed = service.close(AccountingTestSupport.TENANT, existing.getId());
        assertThat(closed.getStatus()).isEqualTo("CLOSED");
    }

    @Test
    void rejectsEndBeforeStart() {
        org.mockito.Mockito.when(repository.findByTenantIdOrderByStartDateDesc(AccountingTestSupport.TENANT))
                .thenReturn(List.of());
        assertThatThrownBy(() -> service.create(AccountingTestSupport.TENANT, "bad",
                LocalDate.of(2025, 3, 21), LocalDate.of(2024, 3, 20)))
                .isInstanceOf(BadRequestException.class);
    }
}
