// Comment: public discussion with moderation, nesting and spam defences.
package com.erp.blog.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "blog_comments")
public class Comment {

    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";
    public static final String SPAM = "SPAM";

    @Id
    private String id;

    @Column(name = "post_id", nullable = false)
    private String postId;

    @Column(name = "parent_id")
    private String parentId;

    @Column(name = "author_name", nullable = false)
    private String authorName;

    @Column(name = "author_email")
    private String authorEmail;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(nullable = false)
    private String body;

    @Column(nullable = false)
    private String status = PENDING;

    /** SHA-256(salt + ip): rate limiting and abuse handling without storing the IP. */
    @Column(name = "ip_hash")
    private String ipHash;

    @Column(name = "moderated_by")
    private String moderatedBy;

    @Column(name = "moderated_at")
    private Instant moderatedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Comment() {
    }

    public Comment(String postId, String parentId, String authorName, String authorEmail, String body,
                   String ipHash, String initialStatus) {
        this.id = UUID.randomUUID().toString();
        this.postId = postId;
        this.parentId = parentId;
        this.authorName = authorName;
        this.authorEmail = authorEmail;
        this.body = body;
        this.ipHash = ipHash;
        this.status = initialStatus;
    }

    public String getId() {
        return id;
    }

    public String getPostId() {
        return postId;
    }

    public String getParentId() {
        return parentId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getAuthorEmail() {
        return authorEmail;
    }

    public String getBody() {
        return body;
    }

    public String getStatus() {
        return status;
    }

    public String getIpHash() {
        return ipHash;
    }

    public String getModeratedBy() {
        return moderatedBy;
    }

    public Instant getModeratedAt() {
        return moderatedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void moderate(String status, String moderatorId) {
        this.status = status;
        this.moderatedBy = moderatorId;
        this.moderatedAt = Instant.now();
    }
}
