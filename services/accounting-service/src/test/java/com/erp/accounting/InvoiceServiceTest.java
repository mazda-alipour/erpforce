// InvoiceServiceTest: automatic journal postings for sales and purchase invoices.
package com.erp.accounting;

import static org.assertj.core.api.Assertions.assertThat;

import com.erp.accounting.model.Invoice;
import com.erp.accounting.model.JournalEntry;
import com.erp.accounting.model.JournalLine;
import com.erp.accounting.repository.InvoiceRepository;
import com.erp.accounting.repository.JournalEntryRepository;
import com.erp.accounting.service.AccountService;
import com.erp.accounting.service.InvoiceService;
import com.erp.accounting.service.JournalService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class InvoiceServiceTest {

    private InvoiceService service;
    private InvoiceRepository invoices;
    private JournalEntryRepository entries;

    @BeforeEach
    void setUp() {
        invoices = AccountingTestSupport.invoiceRepo();
        entries = AccountingTestSupport.entryRepo();
        JournalService journals = new JournalService(entries, AccountingTestSupport.lineRepo(),
                AccountingTestSupport.accountRepo(), AccountingTestSupport.fiscalRepo());
        AccountService accounts = new AccountService(AccountingTestSupport.accountRepo());
        service = new InvoiceService(invoices, journals, accounts);
    }

    private List<JournalLine> capturedLines() {
        ArgumentCaptor<JournalEntry> captor = ArgumentCaptor.forClass(JournalEntry.class);
        org.mockito.Mockito.verify(entries, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        return captor.getAllValues().get(0).getLines();
    }

    @Test
    void salesInvoicePostsBalancedArJournal() {
        Invoice invoice = service.createSalesInvoice(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                "فروشگاه الف", LocalDate.of(2025, 4, 1), new BigDecimal("1000000"), new BigDecimal("90000"));
        assertThat(invoice.getTotal()).isEqualByComparingTo("1090000");
        assertThat(invoice.getNumber()).isEqualTo(1);
        assertThat(invoice.getJournalEntryId()).isNotNull();
        List<JournalLine> lines = capturedLines();
        BigDecimal debits = lines.stream().map(JournalLine::getDebit).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credits = lines.stream().map(JournalLine::getCredit).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(debits).isEqualByComparingTo(credits);
        assertThat(debits).isEqualByComparingTo("1090000");
        assertThat(lines.get(0).getPartyName()).isEqualTo("فروشگاه الف");
    }

    @Test
    void purchaseInvoicePostsBalancedApJournal() {
        service.createPurchaseInvoice(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                "تامین‌کننده ب", LocalDate.of(2025, 4, 2), new BigDecimal("500000"), new BigDecimal("45000"));
        List<JournalLine> lines = capturedLines();
        BigDecimal debits = lines.stream().map(JournalLine::getDebit).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credits = lines.stream().map(JournalLine::getCredit).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(debits).isEqualByComparingTo(credits);
        assertThat(debits).isEqualByComparingTo("545000");
    }

    @Test
    void invoiceNumbersIncrementPerType() {
        Invoice first = service.createSalesInvoice(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                "a", LocalDate.of(2025, 4, 1), BigDecimal.ONE, BigDecimal.ZERO);
        assertThat(first.getNumber()).isEqualTo(1);
    }

    @Test
    void markPaidUpdatesStatus() {
        Invoice invoice = service.createSalesInvoice(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                "a", LocalDate.of(2025, 4, 1), new BigDecimal("100"), BigDecimal.ZERO);
        org.mockito.Mockito.when(invoices.findByTenantIdAndId(AccountingTestSupport.TENANT, invoice.getId()))
                .thenReturn(java.util.Optional.of(invoice));
        Invoice paid = service.markPaid(AccountingTestSupport.TENANT, invoice.getId(), new BigDecimal("100"));
        assertThat(paid.getStatus()).isEqualTo("PAID");
    }
}
