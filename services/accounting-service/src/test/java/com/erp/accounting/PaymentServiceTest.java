// PaymentServiceTest: receipt and payment journal effects plus invoice settlement.
package com.erp.accounting;

import static org.assertj.core.api.Assertions.assertThat;

import com.erp.accounting.model.BankAccount;
import com.erp.accounting.model.Invoice;
import com.erp.accounting.model.JournalEntry;
import com.erp.accounting.model.JournalLine;
import com.erp.accounting.model.PaymentReceipt;
import com.erp.accounting.repository.BankAccountRepository;
import com.erp.accounting.repository.InvoiceRepository;
import com.erp.accounting.repository.JournalEntryRepository;
import com.erp.accounting.model.FiscalYear;
import com.erp.accounting.repository.FiscalYearRepository;
import com.erp.accounting.service.AccountService;
import com.erp.accounting.service.JournalService;
import com.erp.accounting.service.PaymentService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PaymentServiceTest {

    private PaymentService service;
    private JournalEntryRepository entries;
    private InvoiceRepository invoices;
    private BankAccountRepository banks;
    private Invoice invoice;
    private com.erp.accounting.model.BankAccount bank;

    @BeforeEach
    void setUp() {
        entries = AccountingTestSupport.entryRepo();
        invoices = AccountingTestSupport.invoiceRepo();
        banks = AccountingTestSupport.bankRepo();
        FiscalYearRepository fiscalYears = AccountingTestSupport.fiscalRepo();
        bank = new BankAccount(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                "bank", "mellat", "123", "bank-gl", false);
        org.mockito.Mockito.when(banks.findByTenantIdAndId(AccountingTestSupport.TENANT, bank.getId()))
                .thenReturn(Optional.of(bank));
        invoice = new Invoice(AccountingTestSupport.TENANT, AccountingTestSupport.FY, "SALES",
                "فروشگاه الف", LocalDate.of(2025, 4, 1), new BigDecimal("1090000"), BigDecimal.ZERO);
        org.mockito.Mockito.when(invoices.findByTenantIdAndId(AccountingTestSupport.TENANT, invoice.getId()))
                .thenReturn(Optional.of(invoice));
        FiscalYear year = new FiscalYear(AccountingTestSupport.TENANT, "1404",
                LocalDate.of(2025, 3, 21), LocalDate.of(2026, 3, 20));
        org.mockito.Mockito.when(fiscalYears.findById(AccountingTestSupport.FY)).thenReturn(Optional.of(year));
        JournalService journals = new JournalService(entries, AccountingTestSupport.lineRepo(),
                AccountingTestSupport.accountRepo(), fiscalYears);
        AccountService accounts = new AccountService(AccountingTestSupport.accountRepo());
        service = new PaymentService(AccountingTestSupport.receiptRepo(), banks, invoices, journals, accounts);
    }

    private List<JournalLine> capturedLines() {
        ArgumentCaptor<JournalEntry> captor = ArgumentCaptor.forClass(JournalEntry.class);
        org.mockito.Mockito.verify(entries, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        return captor.getAllValues().get(0).getLines();
    }

    @Test
    void receiptDebitsBankAndCreditsAr() {
        PaymentReceipt receipt = service.receipt(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                LocalDate.of(2025, 4, 5), "فروشگاه الف", new BigDecimal("500000"),
                bank.getId(), invoice.getId(), "part payment");
        assertThat(receipt.getJournalEntryId()).isNotNull();
        List<JournalLine> lines = capturedLines();
        BigDecimal debits = lines.stream().map(JournalLine::getDebit).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credits = lines.stream().map(JournalLine::getCredit).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(debits).isEqualByComparingTo(credits);
        assertThat(debits).isEqualByComparingTo("500000");
    }

    @Test
    void receiptMarksInvoicePartial() {
        service.receipt(AccountingTestSupport.TENANT, AccountingTestSupport.FY, LocalDate.of(2025, 4, 5),
                "فروشگاه الف", new BigDecimal("500000"), bank.getId(), invoice.getId(), null);
        assertThat(invoice.getStatus()).isEqualTo("PARTIAL");
    }

    @Test
    void fullPaymentMarksInvoicePaid() {
        service.receipt(AccountingTestSupport.TENANT, AccountingTestSupport.FY, LocalDate.of(2025, 4, 5),
                "فروشگاه الف", new BigDecimal("1090000"), bank.getId(), invoice.getId(), null);
        assertThat(invoice.getStatus()).isEqualTo("PAID");
    }

    @Test
    void paymentDebitsApAndCreditsBank() {
        PaymentReceipt payment = service.payment(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                LocalDate.of(2025, 4, 5), "تامین‌کننده ب", new BigDecimal("200000"), bank.getId(), null, null);
        assertThat(payment.getType()).isEqualTo("PAYMENT");
        List<JournalLine> lines = capturedLines();
        BigDecimal debits = lines.stream().map(JournalLine::getDebit).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(debits).isEqualByComparingTo("200000");
    }
}
