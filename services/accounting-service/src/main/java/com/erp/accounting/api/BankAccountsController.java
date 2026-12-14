// BankAccountsController: banks and cash drawers.
package com.erp.accounting.api;

import com.erp.accounting.model.BankAccount;
import com.erp.accounting.service.BankAccountService;
import com.erp.shared.security.AuthContext;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounting/bank-accounts")
public class BankAccountsController {

    private final BankAccountService banks;

    public BankAccountsController(BankAccountService banks) {
        this.banks = banks;
    }

    public record BankAccountView(String id, String name, String bankName, String accountNumber,
                                  String glAccountId, boolean cash) {
        static BankAccountView of(BankAccount account) {
            return new BankAccountView(account.getId(), account.getName(), account.getBankName(),
                    account.getAccountNumber(), account.getGlAccountId(), account.isCash());
        }
    }

    public record CreateRequest(String fiscalYearId, String name, String bankName, String accountNumber,
                                String glAccountId, boolean cash) {
    }

    @PostMapping
    public BankAccountView create(@RequestBody CreateRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return BankAccountView.of(banks.create(context.tenantId(), request.fiscalYearId(), request.name(),
                request.bankName(), request.accountNumber(), request.glAccountId(), request.cash()));
    }

    @GetMapping
    public List<BankAccountView> list() {
        AuthContext context = AuthContext.current().orElseThrow();
        return banks.list(context.tenantId()).stream().map(BankAccountView::of).toList();
    }
}
