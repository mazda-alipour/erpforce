// InvoicesController: sales and purchase invoices.
package com.erp.accounting.api;

import com.erp.accounting.model.Invoice;
import com.erp.accounting.service.InvoiceService;
import com.erp.shared.security.AuthContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounting/invoices")
public class InvoicesController {

    private final InvoiceService invoices;

    public InvoicesController(InvoiceService invoices) {
        this.invoices = invoices;
    }

    public record InvoiceView(String id, String invoiceType, Long number, String partyName, LocalDate date,
                              BigDecimal subtotal, BigDecimal tax, BigDecimal total, String status,
                              String journalEntryId) {
        static InvoiceView of(Invoice invoice) {
            return new InvoiceView(invoice.getId(), invoice.getInvoiceType(), invoice.getNumber(),
                    invoice.getPartyName(), invoice.getDate(), invoice.getSubtotal(), invoice.getTax(),
                    invoice.getTotal(), invoice.getStatus(), invoice.getJournalEntryId());
        }
    }

    public record CreateRequest(String fiscalYearId, String invoiceType, String partyName, LocalDate date,
                                BigDecimal subtotal, BigDecimal tax) {
    }

    @PostMapping
    public InvoiceView create(@RequestBody CreateRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        Invoice invoice = request.invoiceType().equals("SALES")
                ? invoices.createSalesInvoice(context.tenantId(), request.fiscalYearId(), request.partyName(),
                request.date(), request.subtotal(), request.tax())
                : invoices.createPurchaseInvoice(context.tenantId(), request.fiscalYearId(), request.partyName(),
                request.date(), request.subtotal(), request.tax());
        return InvoiceView.of(invoice);
    }

    @GetMapping
    public List<InvoiceView> list() {
        AuthContext context = AuthContext.current().orElseThrow();
        return invoices.list(context.tenantId()).stream().map(InvoiceView::of).toList();
    }

    @GetMapping("/{id}")
    public InvoiceView get(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return InvoiceView.of(invoices.get(context.tenantId(), id));
    }
}
