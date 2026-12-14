// AccountsController: chart of accounts management.
package com.erp.accounting.api;

import com.erp.accounting.model.Account;
import com.erp.accounting.model.AccountType;
import com.erp.accounting.service.AccountService;
import com.erp.shared.security.AuthContext;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounting/accounts")
public class AccountsController {

    private final AccountService accounts;

    public AccountsController(AccountService accounts) {
        this.accounts = accounts;
    }

    public record AccountView(String id, String code, String name, String type, String parentCode) {
        static AccountView of(Account account) {
            return new AccountView(account.getId(), account.getCode(), account.getName(),
                    account.getType().name(), account.getParentCode());
        }
    }

    public record CreateRequest(String fiscalYearId, String code, String name, AccountType type, String parentCode) {
    }

    @PostMapping
    public AccountView create(@RequestBody CreateRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return AccountView.of(accounts.create(context.tenantId(), request.fiscalYearId(), request.code(),
                request.name(), request.type(), request.parentCode()));
    }

    @GetMapping
    public List<AccountView> list(@RequestParam String fiscalYearId) {
        AuthContext context = AuthContext.current().orElseThrow();
        return accounts.list(context.tenantId(), fiscalYearId).stream().map(AccountView::of).toList();
    }
}
