// ReportsController: trial balance, general ledger and subsidiary ledger endpoints.
package com.erp.accounting.api;

import com.erp.accounting.service.ReportsService;
import com.erp.shared.security.AuthContext;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounting/reports")
public class ReportsController {

    private final ReportsService reports;

    public ReportsController(ReportsService reports) {
        this.reports = reports;
    }

    @GetMapping("/trial-balance")
    public List<ReportsService.TrialBalanceRow> trialBalance(@RequestParam String fiscalYearId) {
        AuthContext context = AuthContext.current().orElseThrow();
        return reports.trialBalance(context.tenantId(), fiscalYearId);
    }

    @GetMapping("/general-ledger")
    public List<ReportsService.LedgerRow> generalLedger(@RequestParam String fiscalYearId,
                                                        @RequestParam String accountId) {
        AuthContext context = AuthContext.current().orElseThrow();
        return reports.generalLedger(context.tenantId(), fiscalYearId, accountId);
    }

    @GetMapping("/subsidiary-ledger")
    public List<ReportsService.LedgerRow> subsidiaryLedger(@RequestParam String fiscalYearId,
                                                           @RequestParam String accountId,
                                                           @RequestParam String party) {
        AuthContext context = AuthContext.current().orElseThrow();
        return reports.subsidiaryLedger(context.tenantId(), fiscalYearId, accountId, party);
    }
}
