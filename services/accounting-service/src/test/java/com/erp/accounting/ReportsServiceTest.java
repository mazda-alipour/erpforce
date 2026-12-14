// ReportsServiceTest: trial balance totals, ledger running balance and party subsidiary ledger.
package com.erp.accounting;

import static org.assertj.core.api.Assertions.assertThat;

import com.erp.accounting.model.Account;
import com.erp.accounting.model.JournalEntry;
import com.erp.accounting.model.JournalLine;
import com.erp.accounting.repository.JournalEntryRepository;
import com.erp.accounting.repository.JournalLineRepository;
import com.erp.accounting.service.AccountService;
import com.erp.accounting.service.ReportsService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReportsServiceTest {

    private ReportsService service;
    private Account ar;
    private Account sales;
    private Account bank;

    @BeforeEach
    void setUp() {
        ar = AccountingTestSupport.account("1101");
        sales = AccountingTestSupport.account("4001");
        bank = AccountingTestSupport.account("1103");
        JournalEntryRepository entries = org.mockito.Mockito.mock(JournalEntryRepository.class);
        JournalLineRepository lines = org.mockito.Mockito.mock(JournalLineRepository.class);

        JournalEntry invoiceEntry = new JournalEntry(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                LocalDate.of(2025, 4, 1), "sales invoice 1", "AUTO");
        invoiceEntry.post(1L);
        invoiceEntry.addLine(new JournalLine(null, ar.getId(), new BigDecimal("1090000"), null, null, "فروشگاه الف"));
        invoiceEntry.addLine(new JournalLine(null, sales.getId(), null, new BigDecimal("1090000"), null, null));

        JournalEntry receiptEntry = new JournalEntry(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                LocalDate.of(2025, 4, 5), "receipt 1", "AUTO");
        receiptEntry.post(2L);
        receiptEntry.addLine(new JournalLine(null, bank.getId(), new BigDecimal("500000"), null, null, null));
        receiptEntry.addLine(new JournalLine(null, ar.getId(), null, new BigDecimal("500000"), null, "فروشگاه الف"));

        org.mockito.Mockito.when(entries.findByTenantIdAndFiscalYearIdOrderByDateAscNumberAsc(
                        AccountingTestSupport.TENANT, AccountingTestSupport.FY))
                .thenReturn(List.of(invoiceEntry, receiptEntry));
        org.mockito.Mockito.when(lines.findByEntryId(invoiceEntry.getId()))
                .thenReturn(invoiceEntry.getLines());
        org.mockito.Mockito.when(lines.findByEntryId(receiptEntry.getId()))
                .thenReturn(receiptEntry.getLines());
        org.mockito.Mockito.when(lines.findByAccountId(ar.getId())).thenReturn(java.util.stream.Stream
                .concat(invoiceEntry.getLines().stream(), receiptEntry.getLines().stream())
                .filter(l -> l.getAccountId().equals(ar.getId())).toList());

        AccountService accounts = org.mockito.Mockito.mock(AccountService.class);
        org.mockito.Mockito.when(accounts.list(AccountingTestSupport.TENANT, AccountingTestSupport.FY))
                .thenReturn(List.of(ar, sales, bank));
        org.mockito.Mockito.when(accounts.byId(AccountingTestSupport.TENANT, ar.getId())).thenReturn(ar);
        org.mockito.Mockito.when(accounts.byId(AccountingTestSupport.TENANT, bank.getId())).thenReturn(bank);
        service = new ReportsService(entries, lines, accounts);
    }

    @Test
    void trialBalanceSumsPerAccount() {
        List<ReportsService.TrialBalanceRow> rows = service.trialBalance(AccountingTestSupport.TENANT,
                AccountingTestSupport.FY);
        var arRow = rows.stream().filter(r -> r.code().equals("1101")).findFirst().orElseThrow();
        assertThat(arRow.debit()).isEqualByComparingTo("1090000");
        assertThat(arRow.credit()).isEqualByComparingTo("500000");
        var salesRow = rows.stream().filter(r -> r.code().equals("4001")).findFirst().orElseThrow();
        assertThat(salesRow.credit()).isEqualByComparingTo("1090000");
    }

    @Test
    void generalLedgerShowsRunningBalance() {
        List<ReportsService.LedgerRow> rows = service.generalLedger(AccountingTestSupport.TENANT,
                AccountingTestSupport.FY, ar.getId());
        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).runningBalance()).isEqualByComparingTo("1090000");
        assertThat(rows.get(1).runningBalance()).isEqualByComparingTo("590000");
    }

    @Test
    void subsidiaryLedgerFiltersByParty() {
        List<ReportsService.LedgerRow> rows = service.subsidiaryLedger(AccountingTestSupport.TENANT,
                AccountingTestSupport.FY, ar.getId(), "فروشگاه الف");
        assertThat(rows).hasSize(2);
        assertThat(rows.get(1).runningBalance()).isEqualByComparingTo("590000");
    }

    @Test
    void trialBalanceTotalDebitEqualsTotalCredit() {
        List<ReportsService.TrialBalanceRow> rows = service.trialBalance(AccountingTestSupport.TENANT,
                AccountingTestSupport.FY);
        BigDecimal totalDebit = rows.stream().map(ReportsService.TrialBalanceRow::debit)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCredit = rows.stream().map(ReportsService.TrialBalanceRow::credit)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(totalDebit).isEqualByComparingTo(totalCredit);
    }
}
