// ErpNextDirectConnectorTest: documented Frappe REST contract of the ERPNext direct connector.
package com.erp.integration.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.erp.shared.exception.BadRequestException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class ErpNextDirectConnectorTest {

    @Test
    void fetchesCustomersThroughDocumentedRestApi() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ErpNextCustomerDirectConnector connector = new ErpNextCustomerDirectConnector(
                restTemplate, "https://erp.example.com", "KEY", "SECRET");
        server.expect(requestTo("https://erp.example.com/api/resource/Customer?limit_page_length=200"))
                .andExpect(header("Authorization", "token KEY:SECRET"))
                .andRespond(withSuccess(
                        "{\"data\":[{\"customer_name\":\"فروشگاه الف\",\"mobile_no\":\"0912\",\"email_id\":\"a@b.com\"}]}",
                        MediaType.APPLICATION_JSON));
        List<Map<String, Object>> rows = connector.fetchRows(null);
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).get("name")).isEqualTo("فروشگاه الف");
        assertThat(rows.get(0).get("phone")).isEqualTo("0912");
        server.verify();
    }

    @Test
    void rejectsWhenUnconfigured() {
        ErpNextCustomerDirectConnector connector = new ErpNextCustomerDirectConnector(
                new RestTemplate(), "", "", "");
        assertThatThrownBy(() -> connector.fetchRows(null)).isInstanceOf(BadRequestException.class);
    }
}
