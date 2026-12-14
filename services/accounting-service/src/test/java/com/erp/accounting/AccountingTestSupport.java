// AccountingTestSupport: shared mocks and fixtures for accounting service tests.
package com.erp.accounting;

import com.erp.accounting.model.Account;
import com.erp.accounting.model.AccountType;
import com.erp.accounting.model.FiscalYear;
import com.erp.accounting.repository.AccountRepository;
import com.erp.accounting.repository.BankAccountRepository;
import com.erp.accounting.repository.ChequeRepository;
import com.erp.accounting.repository.FiscalYearRepository;
import com.erp.accounting.repository.InvoiceRepository;
import com.erp.accounting.repository.JournalEntryRepository;
import com.erp.accounting.repository.JournalLineRepository;
import com.erp.accounting.repository.PaymentReceiptRepository;
import java.util.Optional;
import org.mockito.Mockito;

public final class AccountingTestSupport {

    public static final String TENANT = "tenant-1";
    public static final String FY = "fy-1";

    private AccountingTestSupport() {
    }

    public static Account account(String code) {
        return new Account(TENANT, FY, code, "account " + code, typeFor(code), null);
    }

    public static AccountType typeFor(String code) {
        return switch (code) {
            case "4001" -> AccountType.INCOME;
            case "5101" -> AccountType.EXPENSE;
            case "2101", "2102", "2103" -> AccountType.LIABILITY;
            default -> AccountType.ASSET;
        };
    }

    public static AccountRepository accountRepo() {
        AccountRepository repository = Mockito.mock(AccountRepository.class);
        Mockito.when(repository.findByTenantIdAndId(Mockito.anyString(), Mockito.anyString()))
                .thenAnswer(inv -> Optional.of(account("9999")));
        Mockito.when(repository.findByTenantIdAndFiscalYearIdAndCode(Mockito.anyString(), Mockito.anyString(),
                        Mockito.anyString()))
                .thenAnswer(inv -> Optional.of(account(inv.getArgument(2))));
        Mockito.when(repository.findByTenantIdAndId(Mockito.eq(TENANT), Mockito.anyString()))
                .thenAnswer(inv -> Optional.of(account("9999")));
        Mockito.when(repository.findByTenantIdAndFiscalYearIdAndCode(Mockito.eq(TENANT), Mockito.eq(FY),
                        Mockito.anyString()))
                .thenAnswer(inv -> Optional.of(account(inv.getArgument(2))));
        Mockito.when(repository.save(Mockito.any())).thenAnswer(inv -> inv.getArgument(0));
        Mockito.when(repository.findByTenantIdAndFiscalYearIdOrderByCode(Mockito.eq(TENANT), Mockito.eq(FY)))
                .thenReturn(java.util.List.of());
        return repository;
    }

    public static JournalEntryRepository entryRepo() {
        JournalEntryRepository repository = Mockito.mock(JournalEntryRepository.class);
        java.util.Map<String, com.erp.accounting.model.JournalEntry> saved = new java.util.HashMap<>();
        Mockito.when(repository.save(Mockito.any())).thenAnswer(inv -> {
            com.erp.accounting.model.JournalEntry entry = inv.getArgument(0);
            saved.put(entry.getId(), entry);
            return entry;
        });
        Mockito.when(repository.findById(Mockito.anyString()))
                .thenAnswer(inv -> Optional.ofNullable(saved.get((String) inv.getArgument(0))));
        Mockito.when(repository.findFirstByTenantIdAndFiscalYearIdOrderByNumberDesc(Mockito.anyString(),
                        Mockito.anyString()))
                .thenAnswer(inv -> saved.values().stream()
                        .filter(entry -> entry.getNumber() != null)
                        .max(java.util.Comparator.comparing(com.erp.accounting.model.JournalEntry::getNumber)));
        return repository;
    }

    public static JournalLineRepository lineRepo() {
        JournalLineRepository repository = Mockito.mock(JournalLineRepository.class);
        Mockito.when(repository.save(Mockito.any())).thenAnswer(inv -> inv.getArgument(0));
        return repository;
    }

    public static FiscalYearRepository fiscalRepo() {
        FiscalYearRepository repository = Mockito.mock(FiscalYearRepository.class);
        Mockito.when(repository.save(Mockito.any())).thenAnswer(inv -> inv.getArgument(0));
        Mockito.when(repository.findById(FY)).thenReturn(Optional.of(new FiscalYear(TENANT, "1404",
                java.time.LocalDate.of(2025, 3, 21), java.time.LocalDate.of(2026, 3, 20))));
        return repository;
    }

    public static InvoiceRepository invoiceRepo() {
        InvoiceRepository repository = Mockito.mock(InvoiceRepository.class);
        Mockito.when(repository.save(Mockito.any())).thenAnswer(inv -> inv.getArgument(0));
        Mockito.when(repository.findFirstByTenantIdAndInvoiceTypeOrderByNumberDesc(Mockito.anyString(),
                        Mockito.anyString()))
                .thenReturn(Optional.empty());
        return repository;
    }

    public static BankAccountRepository bankRepo() {
        BankAccountRepository repository = Mockito.mock(BankAccountRepository.class);
        Mockito.when(repository.save(Mockito.any())).thenAnswer(inv -> inv.getArgument(0));
        return repository;
    }

    public static PaymentReceiptRepository receiptRepo() {
        PaymentReceiptRepository repository = Mockito.mock(PaymentReceiptRepository.class);
        Mockito.when(repository.save(Mockito.any())).thenAnswer(inv -> inv.getArgument(0));
        Mockito.when(repository.findFirstByTenantIdAndTypeOrderByNumberDesc(Mockito.anyString(), Mockito.anyString()))
                .thenReturn(Optional.empty());
        return repository;
    }

    public static ChequeRepository chequeRepo() {
        ChequeRepository repository = Mockito.mock(ChequeRepository.class);
        java.util.Map<String, com.erp.accounting.model.Cheque> saved = new java.util.HashMap<>();
        Mockito.when(repository.save(Mockito.any())).thenAnswer(inv -> {
            com.erp.accounting.model.Cheque cheque = inv.getArgument(0);
            saved.put(cheque.getId(), cheque);
            return cheque;
        });
        Mockito.when(repository.findByTenantIdAndId(Mockito.anyString(), Mockito.anyString()))
                .thenAnswer(inv -> Optional.ofNullable(saved.get((String) inv.getArgument(1))));
        return repository;
    }
}
