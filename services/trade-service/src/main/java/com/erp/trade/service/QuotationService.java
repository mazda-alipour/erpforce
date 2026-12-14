// QuotationService: quotation lifecycle without stock or accounting effects.
package com.erp.trade.service;

import com.erp.trade.model.Quotation;
import com.erp.trade.model.QuotationLine;
import com.erp.trade.repository.QuotationRepository;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.NotFoundException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class QuotationService {

    private final QuotationRepository quotations;

    public QuotationService(QuotationRepository quotations) {
        this.quotations = quotations;
    }

    public Quotation create(String tenantId, String partyName, LocalDate date, List<QuotationLine> lines) {
        if (lines == null || lines.isEmpty()) {
            throw new BadRequestException("quotation needs at least one line");
        }
        Quotation quotation = new Quotation(tenantId, partyName, date);
        lines.forEach(quotation::addLine);
        quotation.setNumber(nextNumber(tenantId));
        return quotations.save(quotation);
    }

    public Quotation send(String tenantId, String id) {
        Quotation quotation = get(tenantId, id);
        quotation.send();
        return quotations.save(quotation);
    }

    public Quotation accept(String tenantId, String id) {
        Quotation quotation = get(tenantId, id);
        quotation.accept();
        return quotations.save(quotation);
    }

    public Quotation reject(String tenantId, String id) {
        Quotation quotation = get(tenantId, id);
        quotation.reject();
        return quotations.save(quotation);
    }

    public Quotation get(String tenantId, String id) {
        return quotations.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("quotation not found"));
    }

    public List<Quotation> list(String tenantId) {
        return quotations.findByTenantIdOrderByDateDesc(tenantId);
    }

    private Long nextNumber(String tenantId) {
        return quotations.findFirstByTenantIdOrderByNumberDesc(tenantId)
                .map(quotation -> quotation.getNumber() == null ? 1L : quotation.getNumber() + 1)
                .orElse(1L);
    }
}
