// AiAssistService: writing help (summary, SEO meta, tags, outline) on the shared AI_BASE_URL.
//
// It only *suggests*: nothing is written to the database. With no AI_BASE_URL the
// endpoint answers with a clear 503-style error instead of a fake result.
package com.erp.blog.service;

import com.erp.shared.exception.BadRequestException;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Service
public class AiAssistService {

    private final RestTemplate restTemplate = new RestTemplate();
    private final boolean enabled;
    private final String baseUrl;
    private final String apiKey;
    private final String model;

    public AiAssistService(@Value("${erp.blog.ai-assist-enabled:true}") boolean enabled,
                          @Value("${erp.blog.ai.base-url:}") String baseUrl,
                          @Value("${erp.blog.ai.api-key:}") String apiKey,
                          @Value("${erp.blog.ai.model:}") String model) {
        this.enabled = enabled;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.model = model;
    }

    public record Suggestion(String kind, String value, List<String> tags) {
    }

    public Suggestion suggest(String kind, String title, String plainBody) {
        if (!enabled || baseUrl == null || baseUrl.isBlank() || apiKey == null || apiKey.isBlank()) {
            throw new BadRequestException("دستیار نگارش فعال نیست: AI_BASE_URL و AI_API_KEY را در .env تنظیم کنید");
        }
        String instruction = switch (kind == null ? "summary" : kind) {
            case "summary" -> "خلاصه‌ای ۲ تا ۳ جمله‌ای به فارسی بنویس.";
            case "seo-meta" -> "یک توضیح متا سئو حداکثر ۱۵۵ کاراکتر به فارسی بنویس.";
            case "outline" -> "سرفصل‌های پیشنهادی مقاله را به صورت فهرست بنویس.";
            case "tags" -> "پنج برچسب کوتاه فارسی، جدا شده با کاما.";
            default -> throw new BadRequestException("unknown assist kind: " + kind);
        };
        Map<String, Object> payload = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", "تو دستیار نگارش یک وبلاگ ایرانی هستی. "
                                + "فقط متن نهایی را برگردان، بدون توضیح اضافه."),
                        Map.of("role", "user", "content", instruction + "\n\nعنوان: " + title
                                + "\n\nمتن:\n" + trim(plainBody, 6000))),
                "temperature", 0.4);
        try {
            Map<?, ?> response = restTemplate.exchange(baseUrl.replaceAll("/$", "") + "/chat/completions",
                    org.springframework.http.HttpMethod.POST, new HttpEntity<>(payload, headers()), Map.class)
                    .getBody();
            String text = extract(response);
            return new Suggestion(kind, text, kind == null || "tags".equals(kind)
                    ? List.of(text.split("[،,]")) .stream().map(String::trim).filter(s -> !s.isEmpty()).toList()
                    : List.of());
        } catch (RestClientException exc) {
            throw new BadRequestException("دستیار نگارش پاسخ نداد: " + exc.getMessage());
        }
    }

    private HttpHeaders headers() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);
        return headers;
    }

    private String extract(Map<?, ?> response) {
        if (response == null || !(response.get("choices") instanceof List<?> choices) || choices.isEmpty()) {
            throw new BadRequestException("پاسخ دستیار نگارش خالی بود");
        }
        if (choices.get(0) instanceof Map<?, ?> choice
                && choice.get("message") instanceof Map<?, ?> message) {
            return String.valueOf(message.get("content")).trim();
        }
        throw new BadRequestException("ساختار پاسخ دستیار نگارش ناشناخته بود");
    }

    private String trim(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
