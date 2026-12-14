// BankAccount: a bank or cash drawer linked to its GL account.
package com.erp.accounting.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "bank_accounts")
public class BankAccount {

    @Id
    private String id;

    private String tenantId;

    private String fiscalYearId;

    private String name;

    private String bankName;

    private String accountNumber;

    private String glAccountId;

    private boolean cash;

    protected BankAccount() {
    }

    public BankAccount(String tenantId, String fiscalYearId, String name, String bankName,
                       String accountNumber, String glAccountId, boolean cash) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.fiscalYearId = fiscalYearId;
        this.name = name;
        this.bankName = bankName;
        this.accountNumber = accountNumber;
        this.glAccountId = glAccountId;
        this.cash = cash;
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getFiscalYearId() {
        return fiscalYearId;
    }

    public String getName() {
        return name;
    }

    public String getBankName() {
        return bankName;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getGlAccountId() {
        return glAccountId;
    }

    public boolean isCash() {
        return cash;
    }
}
