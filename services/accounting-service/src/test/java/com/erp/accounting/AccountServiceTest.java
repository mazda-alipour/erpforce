// AccountServiceTest: code uniqueness per fiscal year.
package com.erp.accounting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.erp.accounting.model.Account;
import com.erp.accounting.model.AccountType;
import com.erp.accounting.repository.AccountRepository;
import com.erp.accounting.service.AccountService;
import com.erp.shared.exception.ConflictException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AccountServiceTest {

    private AccountRepository repository;
    private AccountService service;

    @BeforeEach
    void setUp() {
        repository = org.mockito.Mockito.mock(AccountRepository.class);
        org.mockito.Mockito.when(repository.save(org.mockito.Mockito.any()))
                .thenAnswer(inv -> inv.getArgument(0));
        service = new AccountService(repository);
    }

    @Test
    void createsAccountWithCodeAndType() {
        org.mockito.Mockito.when(repository.findByTenantIdAndFiscalYearIdAndCode(
                        AccountingTestSupport.TENANT, AccountingTestSupport.FY, "1101"))
                .thenReturn(Optional.empty());
        Account account = service.create(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                "1101", "hesab", AccountType.ASSET, null);
        assertThat(account.getCode()).isEqualTo("1101");
        assertThat(account.getType()).isEqualTo(AccountType.ASSET);
    }

    @Test
    void rejectsDuplicateCodeInSameFiscalYear() {
        org.mockito.Mockito.when(repository.findByTenantIdAndFiscalYearIdAndCode(
                        AccountingTestSupport.TENANT, AccountingTestSupport.FY, "1101"))
                .thenReturn(Optional.of(AccountingTestSupport.account("1101")));
        assertThatThrownBy(() -> service.create(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                "1101", "duplicate", AccountType.ASSET, null))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void byCodeResolvesStandardAccounts() {
        org.mockito.Mockito.when(repository.findByTenantIdAndFiscalYearIdAndCode(
                        AccountingTestSupport.TENANT, AccountingTestSupport.FY, "1101"))
                .thenReturn(Optional.of(AccountingTestSupport.account("1101")));
        assertThat(service.byCode(AccountingTestSupport.TENANT, AccountingTestSupport.FY,
                com.erp.accounting.service.StandardAccounts.ACCOUNTS_RECEIVABLE).getCode())
                .isEqualTo("1101");
    }
}
