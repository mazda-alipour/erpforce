// BlogAuthorAdminController: approve/suspend/promote authors (blog.admin).
package com.erp.blog.api;

import com.erp.blog.service.AuthorService;
import com.erp.shared.security.AuthContext;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/blog/authors")
public class BlogAuthorAdminController {

    private final AuthorService authors;

    public BlogAuthorAdminController(AuthorService authors) {
        this.authors = authors;
    }

    @GetMapping
    public List<BlogViews.AuthorView> all() {
        return authors.all().stream().map(BlogViews.AuthorView::of).toList();
    }

    @GetMapping("/pending")
    public List<BlogViews.AuthorView> pending() {
        return authors.pending().stream().map(BlogViews.AuthorView::of).toList();
    }

    @PostMapping("/{userId}/approve")
    public BlogViews.AuthorView approve(@PathVariable String userId) {
        AuthContext caller = AuthContext.current().orElseThrow();
        return BlogViews.AuthorView.of(authors.approve(userId, caller));
    }

    @PostMapping("/{userId}/suspend")
    public BlogViews.AuthorView suspend(@PathVariable String userId) {
        AuthContext caller = AuthContext.current().orElseThrow();
        return BlogViews.AuthorView.of(authors.suspend(userId, caller));
    }

    @PostMapping("/{userId}/promote")
    public BlogViews.AuthorView promote(@PathVariable String userId) {
        AuthContext caller = AuthContext.current().orElseThrow();
        return BlogViews.AuthorView.of(authors.promoteToStaff(userId, caller));
    }
}