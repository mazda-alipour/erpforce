// BankAccountService: banks and cash drawers linked to GL accounts.
package com.erp.accounting.service;

import com.erp.accounting.model.BankAccount;
import com.erp.accounting.repository.BankAccountRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BankAccountService {

    private final BankAccountRepository banks;
    private final AccountService accounts;

    public BankAccountService(BankAccountRepository banks, AccountService accounts) {
        this.banks = banks;
        this.accounts = accounts;
    }

    public BankAccount create(String tenantId, String fiscalYearId, String name, String bankName,
                              String accountNumber, String glAccountId, boolean cash) {
        accounts.byId(tenantId, glAccountId);
        return banks.save(new BankAccount(tenantId, fiscalYearId, name, bankName, accountNumber, glAccountId, cash));
    }

    public List<BankAccount> list(String tenantId) {
        return banks.findByTenantId(tenantId);
    }

    public BankAccount get(String tenantId, String id) {
        return banks.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new com.erp.shared.exception.NotFoundException("bank account not found"));
    }
}
