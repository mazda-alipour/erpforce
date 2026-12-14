// ReportService: cross-module overview aggregation and CSV exports.
package com.erp.reporting.service;

import com.erp.reporting.client.ReportClient;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ReportService {

    private final ReportClient client;

    public ReportService(ReportClient client) {
        this.client = client;
    }

    public Map<String, Object> overview(String bearerToken) {
        List<Map<String, Object>> customers = client.list(bearerToken,
                client.tradeUrl() + "/api/v1/customers");
        List<Map<String, Object>> products = client.rawList(bearerToken,
                client.inventoryUrl() + "/api/v1/products");
        List<Map<String, Object>> invoices = client.rawList(bearerToken,
                client.accountingUrl() + "/api/v1/accounting/invoices");
        BigDecimal revenue = invoices.stream()
                .filter(invoice -> "SALES".equals(invoice.get("invoiceType")))
                .map(invoice -> new BigDecimal(String.valueOf(invoice.getOrDefault("total", "0"))))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("customers", customers.size());
        overview.put("products", products.size());
        overview.put("invoices", invoices.size());
        overview.put("sales_revenue", revenue);
        return overview;
    }

    public String exportCsv(String bearerToken, String dataset) {
        List<Map<String, Object>> rows = switch (dataset) {
            case "customers" -> client.list(bearerToken, client.tradeUrl() + "/api/v1/customers");
            case "products" -> client.rawList(bearerToken, client.inventoryUrl() + "/api/v1/products");
            case "invoices" -> client.rawList(bearerToken,
                    client.accountingUrl() + "/api/v1/accounting/invoices");
            default -> new ArrayList<>();
        };
        if (rows.isEmpty()) {
            return "no data\n";
        }
        List<String> columns = new ArrayList<>(rows.get(0).keySet());
        StringBuilder builder = new StringBuilder(String.join(",", columns)).append("\n");
        for (Map<String, Object> row : rows) {
            builder.append(columns.stream()
                    .map(column -> String.valueOf(row.get(column)).replace(",", " "))
                    .reduce((a, b) -> a + "," + b).orElse("")).append("\n");
        }
        return builder.toString();
    }
}
