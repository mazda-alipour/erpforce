// BlogAuthorController: authoring — drafts, editing, submitting for review, AI assist.
//
// Approved contributors and staff share this surface; PostService decides what a
// given caller may do (staff publish directly, contributors go to review).
package com.erp.blog.api;

import com.erp.blog.model.AuthorProfile;
import com.erp.blog.model.Post;
import com.erp.blog.service.AiAssistService;
import com.erp.blog.service.AuthorService;
import com.erp.blog.service.HtmlSanitizer;
import com.erp.blog.service.PostService;
import com.erp.blog.service.TaxonomyService;
import com.erp.shared.security.AuthContext;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/blog")
public class BlogAuthorController {

    private final PostService posts;
    private final AuthorService authors;
    private final TaxonomyService taxonomy;
    private final AiAssistService ai;

    public BlogAuthorController(PostService posts, AuthorService authors, TaxonomyService taxonomy,
                                AiAssistService ai) {
        this.posts = posts;
        this.authors = authors;
        this.taxonomy = taxonomy;
        this.ai = ai;
    }

    public record WriteBody(String title, String subtitle, String excerpt, String bodyHtml,
                            String coverImageUrl, String coverImageAlt, Integer coverWidth,
                            Integer coverHeight, String categorySlug, List<String> tags,
                            Boolean allowComments, String seoTitle, String seoDescription,
                            String canonicalUrl, String ogImageUrl, String slug, String visibility,
                            Boolean featured, Instant scheduledAt) {
        PostService.WriteRequest toRequest() {
            return new PostService.WriteRequest(title, subtitle, excerpt, bodyHtml, coverImageUrl,
                    coverImageAlt, coverWidth, coverHeight, categorySlug, tags, allowComments, seoTitle,
                    seoDescription, canonicalUrl, ogImageUrl, slug, visibility, featured, scheduledAt);
        }
    }

    public record ProfileBody(String displayName, String bio, String avatarUrl, String jobTitle,
                              String websiteUrl, String twitterHandle, String linkedinUrl) {
    }

    public record AssistBody(String kind, String title, String bodyHtml) {
    }

    private BlogViews.PostView view(Post post) {
        return BlogViews.PostView.of(post, taxonomy.categorySlug(post.getCategoryId()));
    }

    @GetMapping("/posts")
    public List<BlogViews.PostView> mine() {
        AuthContext caller = AuthContext.current().orElseThrow();
        return posts.byAuthor(caller.userId()).stream().map(this::view).toList();
    }

    @PostMapping("/posts")
    @ResponseStatus(HttpStatus.CREATED)
    public BlogViews.PostView create(@RequestBody WriteBody body) {
        AuthContext caller = AuthContext.current().orElseThrow();
        AuthorProfile profile = authors.requireWriter(caller);
        return view(posts.create(caller, profile.getDisplayName(), profile.getKind(), body.toRequest()));
    }

    @GetMapping("/posts/{id}")
    public BlogViews.PostView get(@PathVariable String id) {
        AuthContext caller = AuthContext.current().orElseThrow();
        return view(posts.requireVisibleTo(id, caller));
    }

    @PutMapping("/posts/{id}")
    public BlogViews.PostView update(@PathVariable String id, @RequestBody WriteBody body) {
        AuthContext caller = AuthContext.current().orElseThrow();
        return view(posts.update(id, caller, body.toRequest(), "ویرایش"));
    }

    @PostMapping("/posts/{id}/submit")
    public BlogViews.PostView submit(@PathVariable String id) {
        AuthContext caller = AuthContext.current().orElseThrow();
        return view(posts.submit(id, caller));
    }

    @GetMapping("/posts/{id}/revisions")
    public List<BlogViews.RevisionView> revisions(@PathVariable String id) {
        AuthContext caller = AuthContext.current().orElseThrow();
        posts.requireVisibleTo(id, caller);
        return posts.revisionHistory(id).stream().map(BlogViews.RevisionView::of).toList();
    }

    @PostMapping("/assist")
    public AiAssistService.Suggestion assist(@RequestBody AssistBody body) {
        return ai.suggest(body.kind(), body.title(), HtmlSanitizer.toPlainText(body.bodyHtml()));
    }

    @GetMapping("/author/profile")
    public BlogViews.AuthorView myProfile() {
        AuthContext caller = AuthContext.current().orElseThrow();
        return BlogViews.AuthorView.of(authors.byUser(caller.userId()));
    }

    @PostMapping("/author/register")
    @ResponseStatus(HttpStatus.CREATED)
    public BlogViews.AuthorView register(@RequestBody ProfileBody body) {
        AuthContext caller = AuthContext.current().orElseThrow();
        return BlogViews.AuthorView.of(authors.register(caller, body.displayName()));
    }

    @PutMapping("/author/profile")
    public BlogViews.AuthorView updateProfile(@RequestBody ProfileBody body) {
        AuthContext caller = AuthContext.current().orElseThrow();
        return BlogViews.AuthorView.of(authors.updateOwnProfile(caller, body.displayName(), body.bio(),
                body.avatarUrl(), body.jobTitle(), body.websiteUrl(), body.twitterHandle(),
                body.linkedinUrl()));
    }
}