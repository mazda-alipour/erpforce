// AccountService: chart of accounts management with code uniqueness per fiscal year.
package com.erp.accounting.service;

import com.erp.accounting.model.Account;
import com.erp.accounting.model.AccountType;
import com.erp.accounting.repository.AccountRepository;
import com.erp.shared.exception.ConflictException;
import com.erp.shared.exception.NotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AccountService {

    private final AccountRepository accounts;

    public AccountService(AccountRepository accounts) {
        this.accounts = accounts;
    }

    public Account create(String tenantId, String fiscalYearId, String code, String name,
                          AccountType type, String parentCode) {
        accounts.findByTenantIdAndFiscalYearIdAndCode(tenantId, fiscalYearId, code).ifPresent(existing -> {
            throw new ConflictException("account code already exists in this fiscal year");
        });
        return accounts.save(new Account(tenantId, fiscalYearId, code, name, type, parentCode));
    }

    public Account byCode(String tenantId, String fiscalYearId, String code) {
        return accounts.findByTenantIdAndFiscalYearIdAndCode(tenantId, fiscalYearId, code)
                .orElseThrow(() -> new NotFoundException("account " + code + " not found"));
    }

    public Account byId(String tenantId, String id) {
        return accounts.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("account not found"));
    }

    public List<Account> list(String tenantId, String fiscalYearId) {
        return accounts.findByTenantIdAndFiscalYearIdOrderByCode(tenantId, fiscalYearId);
    }
}
