// BlogStatsController: dashboard counters for the blog admin (blog.admin).
package com.erp.blog.api;

import com.erp.blog.service.AuthorService;
import com.erp.blog.service.CommentService;
import com.erp.blog.service.NewsletterService;
import com.erp.blog.service.PostService;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/blog/stats")
public class BlogStatsController {

    private final PostService posts;
    private final CommentService comments;
    private final NewsletterService newsletter;
    private final AuthorService authors;

    public BlogStatsController(PostService posts, CommentService comments, NewsletterService newsletter,
                               AuthorService authors) {
        this.posts = posts;
        this.comments = comments;
        this.newsletter = newsletter;
        this.authors = authors;
    }

    @GetMapping
    public Map<String, Long> overview() {
        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("published", posts.countByStatus("PUBLISHED"));
        stats.put("draft", posts.countByStatus("DRAFT"));
        stats.put("inReview", posts.countByStatus("IN_REVIEW"));
        stats.put("scheduled", posts.countByStatus("SCHEDULED"));
        stats.put("archived", posts.countByStatus("ARCHIVED"));
        stats.put("commentsPending", comments.countByStatus("PENDING"));
        stats.put("commentsApproved", comments.countByStatus("APPROVED"));
        stats.put("authorsPending", (long) authors.pending().size());
        stats.put("authorsTotal", (long) authors.all().size());
        stats.put("subscribersConfirmed", newsletter.confirmedCount());
        return stats;
    }
}
