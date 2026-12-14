// FiscalYearService: fiscal year lifecycle with overlap protection per tenant.
package com.erp.accounting.service;

import com.erp.accounting.model.FiscalYear;
import com.erp.accounting.repository.FiscalYearRepository;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.ForbiddenException;
import com.erp.shared.exception.NotFoundException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class FiscalYearService {

    private final FiscalYearRepository fiscalYears;

    public FiscalYearService(FiscalYearRepository fiscalYears) {
        this.fiscalYears = fiscalYears;
    }

    public FiscalYear create(String tenantId, String title, LocalDate start, LocalDate end) {
        if (!end.isAfter(start)) {
            throw new BadRequestException("fiscal year end must be after start");
        }
        for (FiscalYear existing : fiscalYears.findByTenantIdOrderByStartDateDesc(tenantId)) {
            if (overlaps(existing, start, end)) {
                throw new BadRequestException("fiscal year overlaps with " + existing.getTitle());
            }
        }
        return fiscalYears.save(new FiscalYear(tenantId, title, start, end));
    }

    public FiscalYear get(String tenantId, String id) {
        FiscalYear fiscalYear = fiscalYears.findById(id)
                .orElseThrow(() -> new NotFoundException("fiscal year not found"));
        if (!fiscalYear.getTenantId().equals(tenantId)) {
            throw new ForbiddenException("fiscal year belongs to another tenant");
        }
        return fiscalYear;
    }

    public List<FiscalYear> list(String tenantId) {
        return fiscalYears.findByTenantIdOrderByStartDateDesc(tenantId);
    }

    public FiscalYear close(String tenantId, String id) {
        FiscalYear fiscalYear = get(tenantId, id);
        fiscalYear.close();
        return fiscalYears.save(fiscalYear);
    }

    private boolean overlaps(FiscalYear existing, LocalDate start, LocalDate end) {
        return !existing.getEndDate().isBefore(start) && !existing.getStartDate().isAfter(end);
    }
}
