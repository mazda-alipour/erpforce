// ReportServiceTest: overview aggregation and CSV export with mocked HTTP.
package com.erp.reporting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.erp.reporting.client.ReportClient;
import com.erp.reporting.service.ReportService;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class ReportServiceTest {

    private ReportService service;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplate();
        server = MockRestServiceServer.bindTo(restTemplate).build();
        service = new ReportService(new ReportClient(restTemplate,
                "http://trade-test", "http://inventory-test", "http://accounting-test"));
    }

    private void expectGet(String url, String body) {
        server.expect(requestTo(url))
                .andExpect(header("Authorization", "Bearer tok"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
    }

    @Test
    void overviewAggregatesCountsAndRevenue() {
        expectGet("http://trade-test/api/v1/customers",
                "{\"content\":[{\"id\":\"c1\"},{\"id\":\"c2\"}],\"totalElements\":2}");
        expectGet("http://inventory-test/api/v1/products",
                "[{\"id\":\"p1\"},{\"id\":\"p2\"},{\"id\":\"p3\"}]");
        expectGet("http://accounting-test/api/v1/accounting/invoices",
                "[{\"invoiceType\":\"SALES\",\"total\":\"1000\"},{\"invoiceType\":\"PURCHASE\",\"total\":\"500\"}]");
        Map<String, Object> overview = service.overview("Bearer tok");
        assertThat(overview.get("customers")).isEqualTo(2);
        assertThat(overview.get("products")).isEqualTo(3);
        assertThat(String.valueOf(overview.get("sales_revenue"))).isEqualTo("1000");
        server.verify();
    }

    @Test
    void revenueSumsSalesInvoices() {
        expectGet("http://trade-test/api/v1/customers", "{\"content\":[]}");
        expectGet("http://inventory-test/api/v1/products", "[]");
        expectGet("http://accounting-test/api/v1/accounting/invoices",
                "[{\"invoiceType\":\"SALES\",\"total\":\"1000\"},{\"invoiceType\":\"SALES\",\"total\":\"250\"}]");
        Map<String, Object> overview = service.overview("Bearer tok");
        assertThat(String.valueOf(overview.get("sales_revenue"))).isEqualTo("1250");
    }

    @Test
    void exportCsvFormatsRowsAndEscapesCommas() {
        expectGet("http://trade-test/api/v1/customers",
                "{\"content\":[{\"id\":\"c1\",\"name\":\"a,b\"}]}");
        String csv = service.exportCsv("Bearer tok", "customers");
        assertThat(csv).startsWith("id,name\n");
        assertThat(csv).contains("c1,a b");
    }

    @Test
    void unknownDatasetYieldsNoData() {
        assertThat(service.exportCsv("Bearer tok", "nope")).isEqualTo("no data\n");
    }
}
