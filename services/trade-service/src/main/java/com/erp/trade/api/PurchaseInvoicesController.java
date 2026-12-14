// PurchaseInvoicesController: purchase invoice creation and confirmation.
package com.erp.trade.api;

import com.erp.trade.model.PurchaseInvoice;
import com.erp.trade.model.PurchaseInvoiceLine;
import com.erp.trade.service.PurchaseInvoiceService;
import com.erp.shared.security.AuthContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/purchase-invoices")
public class PurchaseInvoicesController {

    private final PurchaseInvoiceService invoices;

    public PurchaseInvoicesController(PurchaseInvoiceService invoices) {
        this.invoices = invoices;
    }

    public record LineRequest(String productId, String sku, String name, BigDecimal quantity, BigDecimal unitPrice) {
        PurchaseInvoiceLine toLine() {
            return new PurchaseInvoiceLine(productId, sku, name, quantity, unitPrice);
        }
    }

    public record CreateRequest(String supplierId, LocalDate date, BigDecimal tax, String warehouseId,
                                List<LineRequest> lines) {
    }

    public record ConfirmRequest(String fiscalYearId) {
    }

    public record InvoiceView(String id, Long number, String supplierName, LocalDate date, BigDecimal subtotal,
                              BigDecimal tax, BigDecimal total, String status, String effectsStatus) {
        static InvoiceView of(PurchaseInvoice invoice) {
            return new InvoiceView(invoice.getId(), invoice.getNumber(), invoice.getSupplierName(),
                    invoice.getDate(), invoice.subtotal(), invoice.getTax(), invoice.total(),
                    invoice.getStatus(), invoice.getEffectsStatus());
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceView create(@RequestBody CreateRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        List<PurchaseInvoiceLine> lines = request.lines().stream().map(LineRequest::toLine).toList();
        return InvoiceView.of(invoices.create(context.tenantId(), request.supplierId(), request.date(),
                request.tax(), request.warehouseId(), lines));
    }

    @PostMapping("/{id}/confirm")
    public InvoiceView confirm(@PathVariable String id, @RequestBody ConfirmRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return InvoiceView.of(invoices.confirm(context.tenantId(), request.fiscalYearId(), id));
    }

    @GetMapping
    public List<InvoiceView> list() {
        AuthContext context = AuthContext.current().orElseThrow();
        return invoices.list(context.tenantId()).stream().map(InvoiceView::of).toList();
    }
}
