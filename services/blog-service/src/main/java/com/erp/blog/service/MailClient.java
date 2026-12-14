// MailClient: outbound transactional mail for the blog (newsletter double opt-in).
//
// The blog is the only service that needs to mail an anonymous visitor, and a
// cross-service JWT for notification-service would be far more machinery than
// this is worth. Resend is one HTTP call, so we make it here and stay silent
// (log only) when RESEND_API_KEY is not configured — local runs must not fail.
package com.erp.blog.service;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class MailClient {

    private static final Logger log = LoggerFactory.getLogger(MailClient.class);

    private final RestTemplate restTemplate = new RestTemplate();
    private final String apiKey;
    private final String from;
    private final String replyTo;

    public MailClient(@Value("${erp.blog.mail.resend-api-key:}") String apiKey,
                      @Value("${erp.blog.mail.from:}") String from,
                      @Value("${erp.blog.mail.reply-to:}") String replyTo) {
        this.apiKey = apiKey;
        this.from = from;
        this.replyTo = replyTo;
    }

    public boolean enabled() {
        return apiKey != null && !apiKey.isBlank() && from != null && !from.isBlank();
    }

    /** Sends HTML mail; returns false (logged) when Resend is not configured or fails. */
    public boolean send(String to, String subject, String html) {
        if (!enabled()) {
            log.info("mail skipped (RESEND_API_KEY/MAIL_FROM empty): {} → {}", subject, to);
            return false;
        }
        Map<String, Object> payload = replyTo == null || replyTo.isBlank()
                ? Map.of("from", from, "to", List.of(to), "subject", subject, "html", html)
                : Map.of("from", from, "to", List.of(to), "subject", subject, "html", html, "reply_to", replyTo);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);
        try {
            restTemplate.postForEntity("https://api.resend.com/emails", new HttpEntity<>(payload, headers),
                    String.class);
            return true;
        } catch (Exception exc) {
            log.error("resend send failed to {}: {}", to, exc.getMessage());
            return false;
        }
    }

    /** Minimal, brand-agnostic confirm template (inline styles: mail clients ignore <style>). */
    public boolean sendNewsletterConfirm(String to, String siteName, String confirmUrl) {
        String html = """
                <div style="font-family:Tahoma,Arial,sans-serif;line-height:1.9;direction:rtl;text-align:right">
                  <h2 style="margin:0 0 12px">تایید عضویت در خبرنامه %s</h2>
                  <p>برای تکمیل عضویت روی دکمه زیر بزنید. اگر شما این درخواست را نداده‌اید، این ایمیل را نادیده بگیرید.</p>
                  <p style="margin:24px 0">
                    <a href="%s" style="background:#1f6feb;color:#fff;padding:12px 22px;border-radius:6px;
                       text-decoration:none;display:inline-block">تایید ایمیل</a>
                  </p>
                  <p style="color:#666;font-size:12px">اگر دکمه کار نکرد، این نشانی را باز کنید:<br>%s</p>
                </div>
                """.formatted(siteName, confirmUrl, confirmUrl);
        return send(to, "تایید عضویت در خبرنامه " + siteName, html);
    }
}
