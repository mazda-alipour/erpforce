// NewsletterService: double opt-in subscriptions; the token is signed with BLOG_TOKEN_SECRET.
package com.erp.blog.service;

import com.erp.blog.model.NewsletterSubscriber;
import com.erp.blog.repository.NewsletterRepository;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.NotFoundException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.List;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NewsletterService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$");

    private final NewsletterRepository subscribers;
    private final MailClient mail;
    private final boolean enabled;
    private final String tokenSecret;
    private final String siteName;
    private final String publicBlogUrl;

    public NewsletterService(NewsletterRepository subscribers, MailClient mail,
                             @Value("${erp.blog.newsletter-enabled:true}") boolean enabled,
                             @Value("${erp.blog.token-secret:}") String tokenSecret,
                             @Value("${erp.blog.mail.site-name:ERP}") String siteName,
                             @Value("${erp.blog.site-url:}") String publicBlogUrl) {
        this.subscribers = subscribers;
        this.mail = mail;
        this.enabled = enabled;
        this.tokenSecret = tokenSecret;
        this.siteName = siteName;
        this.publicBlogUrl = publicBlogUrl;
    }

    @Transactional
    public NewsletterSubscriber subscribe(String email) {
        if (!enabled) {
            throw new BadRequestException("خبرنامه غیرفعال است");
        }
        String normalized = email == null ? "" : email.trim().toLowerCase();
        if (!EMAIL.matcher(normalized).matches()) {
            throw new BadRequestException("ایمیل معتبر نیست");
        }
        NewsletterSubscriber existing = subscribers.findByEmail(normalized).orElse(null);
        if (existing != null && "CONFIRMED".equals(existing.getStatus())) {
            return existing;   // idempotent: never leak whether the address was known
        }
        String token = sign(normalized);
        NewsletterSubscriber subscriber = existing == null
                ? new NewsletterSubscriber(normalized, token)
                : existing;
        if (existing != null) {
            subscriber.reissue(token);
        }
        NewsletterSubscriber saved = subscribers.save(subscriber);
        mail.sendNewsletterConfirm(normalized, siteName, confirmUrl(publicBlogUrl, token));
        return saved;
    }

    @Transactional
    public NewsletterSubscriber confirm(String token) {
        NewsletterSubscriber subscriber = subscribers.findByConfirmToken(token)
                .orElseThrow(() -> new NotFoundException("لینک تایید نامعتبر است"));
        subscriber.confirm();
        return subscribers.save(subscriber);
    }

    @Transactional
    public void unsubscribe(String email) {
        NewsletterSubscriber subscriber = subscribers.findByEmail(email == null ? "" : email.trim().toLowerCase())
                .orElseThrow(() -> new NotFoundException("این ایمیل در خبرنامه نیست"));
        subscriber.unsubscribe();
        subscribers.save(subscriber);
    }

    /** Emails the newsletter campaign should send to (confirmed, opt-in only). */
    public List<String> confirmedEmails() {
        return subscribers.findByStatusOrderByCreatedAtDesc("CONFIRMED")
                .stream().map(NewsletterSubscriber::getEmail).toList();
    }

    public long confirmedCount() {
        return subscribers.countByStatus("CONFIRMED");
    }

    public Page<NewsletterSubscriber> list(String status, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 200),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)) {
            return subscribers.findAll(pageable);
        }
        return subscribers.findByStatus(status.toUpperCase(), pageable);
    }

    /** CSV export for the campaign tool. */
    public String csv() {
        StringBuilder out = new StringBuilder("email,status,created_at,confirmed_at\n");
        for (NewsletterSubscriber row : subscribers.findAll()) {
            out.append(row.getEmail()).append(',').append(row.getStatus()).append(',')
                    .append(row.getCreatedAt()).append(',')
                    .append(row.getConfirmedAt() == null ? "" : row.getConfirmedAt()).append('\n');
        }
        return out.toString();
    }

    /** Confirm link the mail body should contain (campaign side uses the same helper). */
    public String confirmUrl(String publicBlogUrl, String token) {
        return publicBlogUrl.replaceAll("/$", "") + "/newsletter/confirm?token=" + token;
    }

    private String sign(String value) {
        String secret = tokenSecret == null || tokenSecret.isBlank() ? "dev-blog-token-secret" : tokenSecret;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (Exception exc) {
            throw new IllegalStateException("cannot sign newsletter token", exc);
        }
    }

    /** MessageDigest is kept here so tests can assert tokens never contain the address. */
    static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            StringBuilder out = new StringBuilder();
            for (byte b : digest.digest(value.getBytes(StandardCharsets.UTF_8))) {
                out.append(String.format("%02x", b));
            }
            return out.toString();
        } catch (Exception exc) {
            throw new IllegalStateException(exc);
        }
    }
}
