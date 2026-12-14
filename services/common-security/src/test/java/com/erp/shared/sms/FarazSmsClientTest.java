// FarazSmsClientTest: request payloads and failure handling for the shared SMS client.
package com.erp.shared.sms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class FarazSmsClientTest {

    private RestTemplate restTemplate;
    private MockRestServiceServer server;
    private FarazSmsClient client;

    @BeforeEach
    void setUp() {
        restTemplate = new RestTemplate();
        server = MockRestServiceServer.bindTo(restTemplate).build();
        client = new FarazSmsClient(restTemplate, "https://api2.ippanel.com", "KEY-1", "09120000000");
    }

    @Test
    void sendOtpSimplePostsSingleSmsWithAccessKey() {
        server.expect(requestTo("https://api2.ippanel.com/api/v1/sms/send/webservice/single"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "AccessKey KEY-1"))
                .andExpect(content().json("{\"code\":\"123456\",\"recipients\":[\"09123456789\"],\"sender\":\"09120000000\"}"))
                .andRespond(withSuccess("{\"code\":200}", MediaType.APPLICATION_JSON));
        assertThat(client.sendOtpSimple("09123456789", "123456")).isTrue();
        server.verify();
    }

    @Test
    void sendOtpPatternPostsTemplateVerification() {
        server.expect(requestTo("https://api2.ippanel.com/api/v1/send/verify/patterns"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"code\":\"123456\",\"recipient\":\"09123456789\",\"pattern_id\":\"tpl-77\"}"))
                .andRespond(withSuccess("{\"code\":200}", MediaType.APPLICATION_JSON));
        assertThat(client.sendOtpPattern("09123456789", "123456", "tpl-77")).isTrue();
        server.verify();
    }

    @Test
    void providerErrorIsReportedAsFailure() {
        server.expect(requestTo("https://api2.ippanel.com/api/v1/sms/send/webservice/single"))
                .andRespond(withServerError());
        assertThat(client.sendOtpSimple("09123456789", "123456")).isFalse();
    }

    @Test
    void sendTextEscapesQuotes() {
        server.expect(requestTo("https://api2.ippanel.com/api/v1/sms/send/webservice/single"))
                .andExpect(content().json("{\"code\":\"سلام \\\"ویژه\\\"\",\"recipients\":[\"09123456789\"]}"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        assertThat(client.sendText("09123456789", "سلام \"ویژه\"")).isTrue();
    }
}
