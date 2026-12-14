// BlogEditorController: the editorial queue and its decisions (blog.review).
package com.erp.blog.api;

import com.erp.blog.model.Post;
import com.erp.blog.service.PostService;
import com.erp.blog.service.TaxonomyService;
import com.erp.shared.api.PageResponse;
import com.erp.shared.security.AuthContext;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/blog/review")
public class BlogEditorController {

    private final PostService posts;
    private final TaxonomyService taxonomy;

    public BlogEditorController(PostService posts, TaxonomyService taxonomy) {
        this.posts = posts;
        this.taxonomy = taxonomy;
    }

    public record DecisionBody(String action, String note, Instant scheduledAt) {
    }

    private BlogViews.PostView view(Post post) {
        return BlogViews.PostView.of(post, taxonomy.categorySlug(post.getCategoryId()));
    }

    @GetMapping("/queue")
    public PageResponse<BlogViews.PostView> queue(@RequestParam(defaultValue = "IN_REVIEW") String status,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        Page<Post> result = posts.byStatus(status, page, size);
        return PageResponse.of(result, this::view);
    }

    @PostMapping("/{id}/decide")
    public BlogViews.PostView decide(@PathVariable String id, @RequestBody DecisionBody body) {
        AuthContext caller = AuthContext.current().orElseThrow();
        return view(posts.decide(id, caller, body.action(), body.note(), body.scheduledAt()));
    }
}
