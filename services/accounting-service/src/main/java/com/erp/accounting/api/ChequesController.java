// ChequesController: cheque lifecycle endpoints.
package com.erp.accounting.api;

import com.erp.accounting.model.Cheque;
import com.erp.accounting.service.ChequeService;
import com.erp.shared.security.AuthContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounting/cheques")
public class ChequesController {

    private final ChequeService cheques;

    public ChequesController(ChequeService cheques) {
        this.cheques = cheques;
    }

    public record ChequeView(String id, String direction, String chequeNumber, String bankName, LocalDate dueDate,
                             BigDecimal amount, String partyName, String status) {
        static ChequeView of(Cheque cheque) {
            return new ChequeView(cheque.getId(), cheque.getDirection(), cheque.getChequeNumber(),
                    cheque.getBankName(), cheque.getDueDate(), cheque.getAmount(), cheque.getPartyName(),
                    cheque.getStatus());
        }
    }

    public record CreateRequest(String fiscalYearId, String direction, String chequeNumber, String bankName,
                                LocalDate dueDate, BigDecimal amount, String partyName) {
    }

    public record DepositRequest(String bankAccountId) {
    }

    public record ClearRequest(String fiscalYearId, LocalDate clearedOn) {
    }

    @PostMapping
    public ChequeView create(@RequestBody CreateRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return ChequeView.of(cheques.create(context.tenantId(), request.fiscalYearId(), request.direction(),
                request.chequeNumber(), request.bankName(), request.dueDate(), request.amount(),
                request.partyName()));
    }

    @PostMapping("/{id}/deposit")
    public ChequeView deposit(@PathVariable String id, @RequestBody DepositRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return ChequeView.of(cheques.deposit(context.tenantId(), id, request.bankAccountId()));
    }

    @PostMapping("/{id}/clear")
    public ChequeView clear(@PathVariable String id, @RequestBody ClearRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return ChequeView.of(cheques.clear(context.tenantId(), request.fiscalYearId(), id, request.clearedOn()));
    }

    @PostMapping("/{id}/bounce")
    public ChequeView bounce(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return ChequeView.of(cheques.bounce(context.tenantId(), id));
    }

    @GetMapping
    public List<ChequeView> list(@RequestParam(required = false) String status) {
        AuthContext context = AuthContext.current().orElseThrow();
        return cheques.list(context.tenantId(), status).stream().map(ChequeView::of).toList();
    }
}
