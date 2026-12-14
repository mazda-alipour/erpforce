// FarazSmsClient: REST client for farazsms.com (ippanel) documented send endpoints, shared by services.
package com.erp.shared.sms;

import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.RequestEntity;
import org.springframework.web.client.RestTemplate;

public class FarazSmsClient {

    private static final Logger log = LoggerFactory.getLogger(FarazSmsClient.class);

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String apiKey;
    private final String sender;

    public FarazSmsClient(RestTemplate restTemplate, String baseUrl, String apiKey, String sender) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl == null || baseUrl.isBlank() ? "https://api2.ippanel.com" : baseUrl;
        this.apiKey = apiKey;
        this.sender = sender;
    }

    public boolean sendOtpSimple(String phone, String code) {
        String body = """
                {"code":"%s","recipients":["%s"],"sender":"%s"}
                """.formatted(code, phone, sender);
        return post("/api/v1/sms/send/webservice/single", body);
    }

    public boolean sendOtpPattern(String phone, String code, String templateId) {
        String body = """
                {"code":"%s","sender":"%s","recipient":"%s","pattern_id":"%s"}
                """.formatted(code, sender, phone, templateId);
        return post("/api/v1/send/verify/patterns", body);
    }

    public boolean sendText(String phone, String message) {
        String body = """
                {"code":"%s","recipients":["%s"],"sender":"%s"}
                """.formatted(escape(message), phone, sender);
        return post("/api/v1/sms/send/webservice/single", body);
    }

    private boolean post(String path, String body) {
        try {
            RequestEntity<String> request = RequestEntity
                    .post(URI.create(baseUrl + path))
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "AccessKey " + apiKey)
                    .body(body);
            restTemplate.exchange(request, String.class);
            return true;
        } catch (Exception exc) {
            log.error("farazsms send failed: {}", exc.getMessage());
            return false;
        }
    }

    private String escape(String value) {
        return value == null ? "" : value.replace("\"", "\\\"");
    }
}
