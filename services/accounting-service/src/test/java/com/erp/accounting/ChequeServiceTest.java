// ChequeServiceTest: deposit, clearance with journal posting and bounce paths.
package com.erp.accounting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.erp.accounting.model.BankAccount;
import com.erp.accounting.model.Cheque;
import com.erp.accounting.model.FiscalYear;
import com.erp.accounting.repository.BankAccountRepository;
import com.erp.accounting.repository.ChequeRepository;
import com.erp.accounting.repository.FiscalYearRepository;
import com.erp.accounting.service.AccountService;
import com.erp.accounting.service.ChequeService;
import com.erp.accounting.service.JournalService;
import com.erp.shared.exception.BadRequestException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ChequeServiceTest {

    private ChequeService service;
    private BankAccountRepository banks;
    private BankAccount bank;

    @BeforeEach
    void setUp() {
        ChequeRepository cheques = AccountingTestSupport.chequeRepo();
        banks = AccountingTestSupport.bankRepo();
        FiscalYearRepository fiscalYears = AccountingTestSupport.fiscalRepo();
        bank = new BankAccount(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                "bank", "mellat", "123", "bank-gl", false);
        org.mockito.Mockito.when(banks.findByTenantIdAndId(AccountingTestSupport.TENANT, bank.getId()))
                .thenReturn(Optional.of(bank));
        JournalService journals = new JournalService(AccountingTestSupport.entryRepo(),
                AccountingTestSupport.lineRepo(), AccountingTestSupport.accountRepo(), fiscalYears);
        AccountService accounts = new AccountService(AccountingTestSupport.accountRepo());
        service = new ChequeService(cheques, banks, journals, accounts);
    }

    @Test
    void receivedChequeStartsInHand() {
        Cheque cheque = service.create(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                "RECEIVED", "ch-100", "mellat", LocalDate.of(2025, 6, 1),
                new BigDecimal("1000000"), "فروشگاه الف");
        assertThat(cheque.getStatus()).isEqualTo("IN_HAND");
    }

    @Test
    void depositThenClearPostsJournalForReceivedCheque() {
        Cheque cheque = service.create(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                "RECEIVED", "ch-101", "mellat", LocalDate.of(2025, 6, 1),
                new BigDecimal("1000000"), "فروشگاه الف");
        Cheque deposited = service.deposit(AccountingTestSupport.TENANT, cheque.getId(), bank.getId());
        assertThat(deposited.getStatus()).isEqualTo("DEPOSITED");
        Cheque cleared = service.clear(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                cheque.getId(), LocalDate.of(2025, 6, 3));
        assertThat(cleared.getStatus()).isEqualTo("CLEARED");
        assertThat(cleared.getJournalEntryId()).isNotNull();
    }

    @Test
    void clearWithoutDepositIsRejected() {
        Cheque cheque = service.create(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                "RECEIVED", "ch-102", "mellat", LocalDate.of(2025, 6, 1),
                new BigDecimal("1000"), "x");
        assertThatThrownBy(() -> service.clear(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                cheque.getId(), LocalDate.of(2025, 6, 3)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("deposited");
    }

    @Test
    void issuedChequeNeedsBankAccountToClear() {
        Cheque cheque = service.create(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                "ISSUED", "ch-103", "saman", LocalDate.of(2025, 6, 1),
                new BigDecimal("2000"), "x");
        assertThatThrownBy(() -> service.clear(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                cheque.getId(), LocalDate.of(2025, 6, 3)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("bank account");
    }

    @Test
    void bounceMarksChequeAndCannotBeRepeated() {
        Cheque cheque = service.create(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                "RECEIVED", "ch-104", "mellat", LocalDate.of(2025, 6, 1),
                new BigDecimal("1000"), "x");
        Cheque bounced = service.bounce(AccountingTestSupport.TENANT, cheque.getId());
        assertThat(bounced.getStatus()).isEqualTo("BOUNCED");
        assertThatThrownBy(() -> service.bounce(AccountingTestSupport.TENANT, cheque.getId()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void issuedChequesCannotBeDeposited() {
        Cheque cheque = service.create(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                "ISSUED", "ch-105", "saman", LocalDate.of(2025, 6, 1),
                new BigDecimal("1000"), "x");
        assertThatThrownBy(() -> service.deposit(AccountingTestSupport.TENANT, cheque.getId(), bank.getId()))
                .isInstanceOf(BadRequestException.class);
    }
}
