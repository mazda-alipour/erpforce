// BlogNewsletterController: subscriber list, CSV export and manual removal (blog.admin).
package com.erp.blog.api;

import com.erp.blog.model.NewsletterSubscriber;
import com.erp.blog.service.NewsletterService;
import com.erp.shared.api.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/blog/newsletter")
public class BlogNewsletterController {

    private final NewsletterService newsletter;

    public BlogNewsletterController(NewsletterService newsletter) {
        this.newsletter = newsletter;
    }

    public record EmailBody(String email) {
    }

    @GetMapping
    public PageResponse<BlogViews.SubscriberView> list(@RequestParam(required = false) String status,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "50") int size) {
        Page<NewsletterSubscriber> result = newsletter.list(status, page, size);
        return PageResponse.of(result, BlogViews.SubscriberView::of);
    }

    @GetMapping(value = "/export.csv", produces = "text/csv")
    public String export() {
        return newsletter.csv();
    }

    @PostMapping("/unsubscribe")
    public BlogViews.SubscriberView unsubscribe(@RequestBody EmailBody body) {
        newsletter.unsubscribe(body.email());
        return new BlogViews.SubscriberView(body.email(), "UNSUBSCRIBED", null, null);
    }
}