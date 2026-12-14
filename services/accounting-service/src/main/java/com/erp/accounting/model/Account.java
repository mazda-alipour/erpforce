// Account: one chart-of-accounts node per tenant and fiscal year.
package com.erp.accounting.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    private String id;

    private String tenantId;

    private String fiscalYearId;

    private String code;

    private String name;

    @Enumerated(EnumType.STRING)
    private AccountType type;

    private String parentCode;

    protected Account() {
    }

    public Account(String tenantId, String fiscalYearId, String code, String name, AccountType type, String parentCode) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.fiscalYearId = fiscalYearId;
        this.code = code;
        this.name = name;
        this.type = type;
        this.parentCode = parentCode;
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

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public AccountType getType() {
        return type;
    }

    public String getParentCode() {
        return parentCode;
    }
}
