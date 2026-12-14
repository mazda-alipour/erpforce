// AccountType: the five standard GL account classes.
package com.erp.accounting.model;

public enum AccountType {
    ASSET,
    LIABILITY,
    EQUITY,
    INCOME,
    EXPENSE;

    public boolean debitNormal() {
        return this == ASSET || this == EXPENSE;
    }
}
