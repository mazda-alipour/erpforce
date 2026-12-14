// FiscalYearsController: fiscal year CRUD and closing.
package com.erp.accounting.api;

import com.erp.accounting.model.FiscalYear;
import com.erp.accounting.service.FiscalYearService;
import com.erp.shared.security.AuthContext;
import java.time.LocalDate;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounting/fiscal-years")
public class FiscalYearsController {

    private final FiscalYearService fiscalYears;

    public FiscalYearsController(FiscalYearService fiscalYears) {
        this.fiscalYears = fiscalYears;
    }

    public record FiscalYearView(String id, String title, LocalDate startDate, LocalDate endDate, String status) {
        static FiscalYearView of(FiscalYear year) {
            return new FiscalYearView(year.getId(), year.getTitle(), year.getStartDate(), year.getEndDate(),
                    year.getStatus());
        }
    }

    public record CreateRequest(String title, LocalDate startDate, LocalDate endDate) {
    }

    @PostMapping
    public FiscalYearView create(@RequestBody CreateRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return FiscalYearView.of(fiscalYears.create(context.tenantId(), request.title(),
                request.startDate(), request.endDate()));
    }

    @GetMapping
    public List<FiscalYearView> list() {
        AuthContext context = AuthContext.current().orElseThrow();
        return fiscalYears.list(context.tenantId()).stream().map(FiscalYearView::of).toList();
    }

    @GetMapping("/{id}")
    public FiscalYearView get(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return FiscalYearView.of(fiscalYears.get(context.tenantId(), id));
    }

    @PostMapping("/{id}/close")
    public FiscalYearView close(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return FiscalYearView.of(fiscalYears.close(context.tenantId(), id));
    }
}
