// BlogTaxonomyController: categories and tags — admin-managed, used by both the
// editor (pickers) and the public pages (slugs) (blog.admin).
package com.erp.blog.api;

import com.erp.blog.model.Category;
import com.erp.blog.model.Tag;
import com.erp.blog.service.TaxonomyService;
import com.erp.shared.security.AuthContext;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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
public class BlogTaxonomyController {

    private final TaxonomyService taxonomy;

    public BlogTaxonomyController(TaxonomyService taxonomy) {
        this.taxonomy = taxonomy;
    }

    public record CategoryBody(String name, String description, int sortOrder) {
    }

    public record TagBody(String name) {
    }

    /** Tag with its published-post count; a tag under the threshold should not be indexed. */
    public record TagWithCount(String slug, String name, long publishedPosts) {
    }

    @GetMapping("/categories")
    public List<BlogViews.CategoryView> categories() {
        return taxonomy.categories().stream().map(BlogViews.CategoryView::of).toList();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public BlogViews.CategoryView createCategory(@RequestBody CategoryBody body) {
        AuthContext caller = AuthContext.current().orElseThrow();
        Category category = taxonomy.createCategory(caller, body.name(), body.description(), body.sortOrder());
        return BlogViews.CategoryView.of(category);
    }

    @PutMapping("/categories/{slug}")
    public BlogViews.CategoryView updateCategory(@PathVariable String slug, @RequestBody CategoryBody body) {
        AuthContext caller = AuthContext.current().orElseThrow();
        return BlogViews.CategoryView.of(taxonomy.updateCategory(caller, slug, body.name(),
                body.description(), body.sortOrder()));
    }

    @GetMapping("/tags")
    public List<TagWithCount> tags() {
        return taxonomy.tags().stream()
                .map(tag -> new TagWithCount(tag.getSlug(), tag.getName(), taxonomy.publishedCount(tag.getSlug())))
                .toList();
    }

    @PostMapping("/tags")
    @ResponseStatus(HttpStatus.CREATED)
    public BlogViews.TagView createTag(@RequestBody TagBody body) {
        AuthContext caller = AuthContext.current().orElseThrow();
        Tag tag = taxonomy.createTag(caller, body.name());
        return BlogViews.TagView.of(tag);
    }

    @DeleteMapping("/tags/{slug}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTag(@PathVariable String slug) {
        AuthContext caller = AuthContext.current().orElseThrow();
        taxonomy.deleteTag(caller, slug);
    }
}