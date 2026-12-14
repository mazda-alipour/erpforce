// PaymentsController: receipts and payments.
package com.erp.accounting.api;

import com.erp.accounting.model.PaymentReceipt;
import com.erp.accounting.service.PaymentService;
import com.erp.shared.security.AuthContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounting/payments")
public class PaymentsController {

    private final PaymentService payments;

    public PaymentsController(PaymentService payments) {
        this.payments = payments;
    }

    public record PaymentView(String id, String type, Long number, LocalDate date, String partyName,
                              BigDecimal amount, String journalEntryId) {
        static PaymentView of(PaymentReceipt receipt) {
            return new PaymentView(receipt.getId(), receipt.getType(), receipt.getNumber(), receipt.getDate(),
                    receipt.getPartyName(), receipt.getAmount(), receipt.getJournalEntryId());
        }
    }

    public record CreateRequest(String fiscalYearId, String type, LocalDate date, String partyName,
                                BigDecimal amount, String bankAccountId, String invoiceId, String description) {
    }

    @PostMapping
    public PaymentView create(@RequestBody CreateRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        PaymentReceipt receipt = request.type().equals("RECEIPT")
                ? payments.receipt(context.tenantId(), request.fiscalYearId(), request.date(), request.partyName(),
                request.amount(), request.bankAccountId(), request.invoiceId(), request.description())
                : payments.payment(context.tenantId(), request.fiscalYearId(), request.date(), request.partyName(),
                request.amount(), request.bankAccountId(), request.invoiceId(), request.description());
        return PaymentView.of(receipt);
    }
}
