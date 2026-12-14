// BlogPublicController: the anonymous surface of the blog (no token, cached, SEO-facing).
//
// Everything here is reachable at /api/v1/blog/public/** which the gateway and this
// service both treat as a public read route. Writes exposed here are the visitor
// ones only: comment, newsletter opt-in, view/like counters.
package com.erp.blog.api;

import com.erp.blog.model.NewsletterSubscriber;
import com.erp.blog.model.Post;
import com.erp.blog.service.AuthorService;
import com.erp.blog.service.CommentService;
import com.erp.blog.service.NewsletterService;
import com.erp.blog.service.PostService;
import com.erp.blog.service.TaxonomyService;
import com.erp.shared.api.PageResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/blog/public")
public class BlogPublicController {

    private final PostService posts;
    private final CommentService comments;
    private final NewsletterService newsletter;
    private final TaxonomyService taxonomy;
    private final AuthorService authors;

    public BlogPublicController(PostService posts, CommentService comments, NewsletterService newsletter,
                                TaxonomyService taxonomy, AuthorService authors) {
        this.posts = posts;
        this.comments = comments;
        this.newsletter = newsletter;
        this.taxonomy = taxonomy;
        this.authors = authors;
    }

    public record CommentRequest(String authorName, String authorEmail, String body, String parentId,
                                 String website) {   // `website` is a honeypot field
    }

    public record CommentAccepted(String status, String message) {
    }

    public record EmailRequest(String email) {
    }

    public record TokenRequest(String token) {
    }

    public record AuthorPage(BlogViews.AuthorView author, List<BlogViews.PostCardView> posts) {
    }

    public record CounterView(String slug, long viewCount, long likeCount) {
    }

    @GetMapping("/posts")
    public PageResponse<BlogViews.PostCardView> list(@RequestParam(required = false) String category,
                                                     @RequestParam(required = false) String tag,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "12") int size) {
        Page<Post> result = tag != null && !tag.isBlank()
                ? posts.publishedByTag(tag, page, size)
                : posts.published(category, page, size);
        return PageResponse.of(result, post -> BlogViews.PostCardView.of(post, taxonomy.categorySlug(post.getCategoryId())));
    }

    @GetMapping("/posts/{slug}")
    public BlogViews.PostView bySlug(@PathVariable String slug) {
        Post post = posts.publicBySlug(slug)
                .orElseThrow(() -> new com.erp.shared.exception.NotFoundException("post not found"));
        return BlogViews.PostView.of(post, taxonomy.categorySlug(post.getCategoryId()));
    }

    @GetMapping("/posts/{slug}/comments")
    public List<BlogViews.CommentView> comments(@PathVariable String slug) {
        return comments.approved(slug).stream().map(BlogViews.CommentView::of).toList();
    }

    @PostMapping("/posts/{slug}/comments")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CommentAccepted comment(@PathVariable String slug, @RequestBody CommentRequest request,
                                   HttpServletRequest http) {
        comments.submit(slug, request.authorName(), request.authorEmail(), request.body(), request.parentId(),
                clientIp(http), request.website());
        return new CommentAccepted("PENDING", "نظر شما ثبت شد و پس از تایید منتشر می‌شود");
    }

    @PostMapping("/posts/{slug}/view")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void view(@PathVariable String slug) {
        posts.registerView(slug);
    }

    @PostMapping("/posts/{slug}/like")
    public CounterView like(@PathVariable String slug) {
        Post post = posts.registerLike(slug);
        return new CounterView(post.getSlug(), post.getViewCount(), post.getLikeCount());
    }

    @GetMapping("/search")
    public PageResponse<BlogViews.PostCardView> search(@RequestParam(name = "q", defaultValue = "") String query,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "12") int size) {
        List<Post> hits = posts.searchViaIndex(query, page, size);
        if (!hits.isEmpty()) {
            return new PageResponse<>(hits.stream()
                    .map(post -> BlogViews.PostCardView.of(post, taxonomy.categorySlug(post.getCategoryId())))
                    .toList(), page, size, hits.size(), 1);
        }
        return PageResponse.of(posts.searchFallback(query, page, size),
                post -> BlogViews.PostCardView.of(post, taxonomy.categorySlug(post.getCategoryId())));
    }

    @GetMapping("/categories")
    public List<BlogViews.CategoryView> categories() {
        return taxonomy.categories().stream().map(BlogViews.CategoryView::of).toList();
    }

    @GetMapping("/tags")
    public List<BlogViews.TagView> tags() {
        return taxonomy.tags().stream().map(BlogViews.TagView::of).toList();
    }

    @GetMapping("/authors/{userId}")
    public AuthorPage author(@PathVariable String userId) {
        return new AuthorPage(BlogViews.AuthorView.of(authors.publicProfile(userId)),
                posts.byAuthor(userId).stream()
                        .filter(Post::isIndexable)
                        .map(post -> BlogViews.PostCardView.of(post, taxonomy.categorySlug(post.getCategoryId())))
                        .toList());
    }

    /** Old slug → current slug, so the frontend can answer 301 instead of 404. */
    @GetMapping("/redirect")
    public CounterView redirect(@RequestParam String from) {
        return posts.redirectTargetFor(from)
                .map(slug -> new CounterView(slug, 0, 0))
                .orElseThrow(() -> new com.erp.shared.exception.NotFoundException("no redirect"));
    }

    @PostMapping("/newsletter/subscribe")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CommentAccepted subscribe(@RequestBody EmailRequest request) {
        newsletter.subscribe(request.email());
        return new CommentAccepted("PENDING", "لینک تایید به ایمیل شما ارسال شد");
    }

    @PostMapping("/newsletter/confirm")
    public CommentAccepted confirm(@RequestBody TokenRequest request) {
        NewsletterSubscriber subscriber = newsletter.confirm(request.token());
        return new CommentAccepted(subscriber.getStatus(), "عضویت شما تایید شد");
    }

    @PostMapping("/newsletter/unsubscribe")
    public CommentAccepted unsubscribe(@RequestBody EmailRequest request) {
        newsletter.unsubscribe(request.email());
        return new CommentAccepted("UNSUBSCRIBED", "عضویت شما لغو شد");
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
