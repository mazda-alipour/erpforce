// ReportsController: overview and CSV export endpoints.
package com.erp.reporting.api;

import com.erp.reporting.service.ReportService;
import com.erp.shared.security.AuthContext;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReportsController {

    private final ReportService reports;

    public ReportsController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/api/v1/reports/overview")
    public Map<String, Object> overview(jakarta.servlet.http.HttpServletRequest http) {
        AuthContext.current().orElseThrow();
        return reports.overview(http.getHeader("Authorization"));
    }

    @GetMapping("/api/v1/reports/export")
    public ResponseEntity<String> export(@RequestParam String dataset,
                                         jakarta.servlet.http.HttpServletRequest http) {
        AuthContext.current().orElseThrow();
        String csv = reports.exportCsv(http.getHeader("Authorization"), dataset);
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=" + dataset + ".csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
