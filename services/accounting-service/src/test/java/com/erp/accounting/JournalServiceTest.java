// JournalServiceTest: balance validation, numbering and fiscal year guards.
package com.erp.accounting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.erp.accounting.model.Account;
import com.erp.accounting.model.FiscalYear;
import com.erp.accounting.model.JournalEntry;
import com.erp.accounting.repository.AccountRepository;
import com.erp.accounting.repository.FiscalYearRepository;
import com.erp.accounting.repository.JournalEntryRepository;
import com.erp.accounting.repository.JournalLineRepository;
import com.erp.accounting.service.JournalService;
import com.erp.shared.exception.BadRequestException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JournalServiceTest {

    private JournalService service;
    private JournalEntryRepository entries;

    @BeforeEach
    void setUp() {
        entries = AccountingTestSupport.entryRepo();
        JournalLineRepository lines = AccountingTestSupport.lineRepo();
        AccountRepository accounts = AccountingTestSupport.accountRepo();
        FiscalYearRepository fiscalYears = AccountingTestSupport.fiscalRepo();
        service = new JournalService(entries, lines, accounts, fiscalYears);
    }

    private JournalService.LineInput line(String accountId, String debit, String credit) {
        return new JournalService.LineInput(accountId, debit == null ? null : new BigDecimal(debit),
                credit == null ? null : new BigDecimal(credit), null, null);
    }

    private JournalService.CreateEntryInput input(List<JournalService.LineInput> lines) {
        return new JournalService.CreateEntryInput(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                LocalDate.of(2025, 4, 1), "test entry", lines);
    }

    @Test
    void createsBalancedDraftEntry() {
        Account debitAccount = AccountingTestSupport.account("1101");
        Account creditAccount = AccountingTestSupport.account("4001");
        JournalEntry entry = service.createDraft(input(List.of(
                line(debitAccount.getId(), "100000", null),
                line(creditAccount.getId(), null, "100000"))));
        assertThat(entry.getStatus()).isEqualTo("DRAFT");
        assertThat(entry.getLines()).hasSize(2);
    }

    @Test
    void rejectsUnbalancedEntry() {
        Account debitAccount = AccountingTestSupport.account("1101");
        Account creditAccount = AccountingTestSupport.account("4001");
        assertThatThrownBy(() -> service.createDraft(input(List.of(
                line(debitAccount.getId(), "100000", null),
                line(creditAccount.getId(), null, "90000")))))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not balanced");
    }

    @Test
    void postAssignsSequentialNumberAndStatus() {
        Account debitAccount = AccountingTestSupport.account("1101");
        Account creditAccount = AccountingTestSupport.account("4001");
        JournalEntry entry = service.createDraft(input(List.of(
                line(debitAccount.getId(), "500", null),
                line(creditAccount.getId(), null, "500"))));
        JournalEntry posted = service.post(AccountingTestSupport.TENANT, entry.getId());
        assertThat(posted.getStatus()).isEqualTo("POSTED");
        assertThat(posted.getNumber()).isEqualTo(1);
    }

    @Test
    void rejectsEntryOutsideFiscalYearRange() {
        JournalService.CreateEntryInput outside = new JournalService.CreateEntryInput(
                AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                LocalDate.of(2027, 6, 1), "outside", List.of(
                line("a-1", "1", null), line("a-2", null, "1")));
        assertThatThrownBy(() -> service.createDraft(outside))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("outside fiscal year");
    }

    @Test
    void rejectsClosedFiscalYear() {
        FiscalYear closedYear = new FiscalYear(AccountingTestSupport.TENANT, "closed",
                LocalDate.of(2025, 3, 21), LocalDate.of(2026, 3, 20));
        closedYear.close();
        FiscalYearRepository fiscalYears = org.mockito.Mockito.mock(FiscalYearRepository.class);
        org.mockito.Mockito.when(fiscalYears.findById(AccountingTestSupport.FY))
                .thenReturn(Optional.of(closedYear));
        JournalService closedService = new JournalService(entries, AccountingTestSupport.lineRepo(),
                AccountingTestSupport.accountRepo(), fiscalYears);
        assertThatThrownBy(() -> closedService.createDraft(input(List.of(
                line("a-1", "1", null), line("a-2", null, "1")))))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("closed");
    }

    @Test
    void postingTwiceIsRejected() {
        Account debitAccount = AccountingTestSupport.account("1101");
        Account creditAccount = AccountingTestSupport.account("4001");
        JournalEntry entry = service.createDraft(input(List.of(
                line(debitAccount.getId(), "5", null),
                line(creditAccount.getId(), null, "5"))));
        service.post(AccountingTestSupport.TENANT, entry.getId());
        assertThatThrownBy(() -> service.post(AccountingTestSupport.TENANT, entry.getId()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already posted");
    }
}
