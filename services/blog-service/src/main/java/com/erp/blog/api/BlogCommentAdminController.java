// BlogCommentAdminController: the comment moderation queue (blog.review).
package com.erp.blog.api;

import com.erp.blog.model.Comment;
import com.erp.blog.service.CommentService;
import com.erp.shared.api.PageResponse;
import com.erp.shared.security.AuthContext;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/blog/comments")
public class BlogCommentAdminController {

    private final CommentService comments;

    public BlogCommentAdminController(CommentService comments) {
        this.comments = comments;
    }

    public record ModerateBody(String status) {
    }

    @GetMapping("/queue")
    public PageResponse<BlogViews.ModeratedCommentView> queue(@RequestParam(defaultValue = "PENDING") String status,
                                                              @RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "20") int size) {
        Page<Comment> result = comments.queue(status, page, size);
        return PageResponse.of(result, BlogViews.ModeratedCommentView::of);
    }

    @PostMapping("/{id}/moderate")
    public BlogViews.ModeratedCommentView moderate(@PathVariable String id, @RequestBody ModerateBody body) {
        AuthContext caller = AuthContext.current().orElseThrow();
        return BlogViews.ModeratedCommentView.of(comments.moderate(id, caller, body.status()));
    }
}
