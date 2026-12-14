// QuotationsController: quotation lifecycle endpoints.
package com.erp.trade.api;

import com.erp.trade.model.Quotation;
import com.erp.trade.model.QuotationLine;
import com.erp.trade.service.QuotationService;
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
@RequestMapping("/api/v1/quotations")
public class QuotationsController {

    private final QuotationService quotations;

    public QuotationsController(QuotationService quotations) {
        this.quotations = quotations;
    }

    public record LineRequest(String sku, String name, BigDecimal quantity, BigDecimal unitPrice) {
        QuotationLine toLine() {
            return new QuotationLine(sku, name, quantity, unitPrice);
        }
    }

    public record CreateRequest(String partyName, LocalDate date, List<LineRequest> lines) {
    }

    public record QuotationView(String id, Long number, String partyName, LocalDate date, BigDecimal total,
                                String status) {
        static QuotationView of(Quotation quotation) {
            return new QuotationView(quotation.getId(), quotation.getNumber(), quotation.getPartyName(),
                    quotation.getDate(), quotation.total(), quotation.getStatus());
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuotationView create(@RequestBody CreateRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        List<QuotationLine> lines = request.lines().stream().map(LineRequest::toLine).toList();
        return QuotationView.of(quotations.create(context.tenantId(), request.partyName(), request.date(), lines));
    }

    @PostMapping("/{id}/send")
    public QuotationView send(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return QuotationView.of(quotations.send(context.tenantId(), id));
    }

    @PostMapping("/{id}/accept")
    public QuotationView accept(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return QuotationView.of(quotations.accept(context.tenantId(), id));
    }

    @PostMapping("/{id}/reject")
    public QuotationView reject(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return QuotationView.of(quotations.reject(context.tenantId(), id));
    }

    @GetMapping
    public List<QuotationView> list() {
        AuthContext context = AuthContext.current().orElseThrow();
        return quotations.list(context.tenantId()).stream().map(QuotationView::of).toList();
    }
}
