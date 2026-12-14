// CommentService: moderated public discussion with spam defences.
package com.erp.blog.service;

import com.erp.blog.model.Comment;
import com.erp.blog.model.Post;
import com.erp.blog.repository.CommentRepository;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.ForbiddenException;
import com.erp.shared.exception.NotFoundException;
import com.erp.shared.security.AuthContext;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommentService {

    private static final int MAX_PER_HOUR_PER_SENDER = 5;
    private static final int MAX_DEPTH = 2;

    private final CommentRepository comments;
    private final PostService posts;
    private final boolean enabled;
    private final String moderation;
    private final String ipSalt;

    public CommentService(CommentRepository comments, PostService posts,
                          @Value("${erp.blog.comments-enabled:true}") boolean enabled,
                          @Value("${erp.blog.comment-moderation:always}") String moderation,
                          @Value("${erp.blog.comment-ip-salt:}") String ipSalt) {
        this.comments = comments;
        this.posts = posts;
        this.enabled = enabled;
        this.moderation = moderation;
        this.ipSalt = ipSalt;
    }

    @Transactional
    public Comment submit(String slug, String authorName, String authorEmail, String body, String parentId,
                          String remoteAddress, String honeypot) {
        if (!enabled) {
            throw new ForbiddenException("comments are disabled");
        }
        if (honeypot != null && !honeypot.isBlank()) {
            throw new BadRequestException("rejected");
        }
        if (authorName == null || authorName.isBlank() || body == null || body.trim().length() < 3) {
            throw new BadRequestException("نام و متن نظر الزامی است");
        }
        Post post = posts.publicBySlug(slug).orElseThrow(() -> new NotFoundException("post not found"));
        if (!post.isAllowComments()) {
            throw new ForbiddenException("comments are closed for this post");
        }
        String ipHash = hash(remoteAddress);
        long recent = comments.countByIpHashAndCreatedAtAfter(ipHash, Instant.now().minus(1, ChronoUnit.HOURS));
        if (recent >= MAX_PER_HOUR_PER_SENDER) {
            throw new BadRequestException("تعداد نظرات شما زیاد است؛ کمی بعد تلاش کنید");
        }
        if (parentId != null && !parentId.isBlank()) {
            Comment parent = comments.findById(parentId)
                    .orElseThrow(() -> new BadRequestException("parent comment not found"));
            if (!parent.getPostId().equals(post.getId()) || parent.getParentId() != null) {
                throw new BadRequestException("only one level of replies is allowed");
            }
        }
        String initial = "auto".equalsIgnoreCase(moderation) ? Comment.APPROVED : Comment.PENDING;
        return comments.save(new Comment(post.getId(), parentId, authorName.trim(), authorEmail,
                body.trim(), ipHash, initial));
    }

    public List<Comment> approved(String slug) {
        Post post = posts.publicBySlug(slug).orElseThrow(() -> new NotFoundException("post not found"));
        return comments.findByPostIdAndStatusOrderByCreatedAtAsc(post.getId(), Comment.APPROVED);
    }

    public long approvedCount(String postId) {
        return comments.countByPostIdAndStatus(postId, Comment.APPROVED);
    }

    public Page<Comment> queue(String status, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Direction.ASC, "createdAt"));
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)) {
            return Page.empty(pageable);
        }
        return comments.findByStatus(status.toUpperCase(), pageable);
    }

    public List<Comment> allOfPost(String postId) {
        return comments.findByPostId(postId);
    }

    public long countByStatus(String status) {
        return comments.countByStatus(status.toUpperCase());
    }

    @Transactional
    public Comment moderate(String commentId, AuthContext caller, String status) {
        Comment comment = comments.findById(commentId)
                .orElseThrow(() -> new NotFoundException("comment not found"));
        String normalized = status == null ? "" : status.toUpperCase();
        if (!List.of(Comment.APPROVED, Comment.REJECTED, Comment.SPAM).contains(normalized)) {
            throw new BadRequestException("status must be APPROVED, REJECTED or SPAM");
        }
        comment.moderate(normalized, caller.userId());
        return comments.save(comment);
    }

    /** Depth guard kept public for tests: replies may only hang off a top-level comment. */
    public int maxDepth() {
        return MAX_DEPTH;
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((ipSalt + "|" + (value == null ? "" : value))
                    .getBytes(StandardCharsets.UTF_8));
            StringBuilder out = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                out.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
            }
            return out.toString();
        } catch (NoSuchAlgorithmException exc) {
            throw new IllegalStateException("SHA-256 unavailable", exc);
        }
    }
}
