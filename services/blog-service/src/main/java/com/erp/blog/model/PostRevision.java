// PostRevision: immutable snapshot of every saved version, for editorial history.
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
@Table(name = "blog_post_revisions")
public class PostRevision {

    @Id
    private String id;

    @Column(name = "post_id", nullable = false)
    private String postId;

    @Column(name = "version_no", nullable = false)
    private int versionNo;

    @Column(nullable = false)
    private String title;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "body_html", nullable = false)
    private String bodyHtml;

    @Column(name = "edited_by", nullable = false)
    private String editedBy;

    @Column(name = "change_note")
    private String changeNote;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected PostRevision() {
    }

    public PostRevision(String postId, int versionNo, String title, String bodyHtml, String editedBy,
                        String changeNote) {
        this.id = UUID.randomUUID().toString();
        this.postId = postId;
        this.versionNo = versionNo;
        this.title = title;
        this.bodyHtml = bodyHtml;
        this.editedBy = editedBy;
        this.changeNote = changeNote;
    }

    public String getId() {
        return id;
    }

    public String getPostId() {
        return postId;
    }

    public int getVersionNo() {
        return versionNo;
    }

    public String getTitle() {
        return title;
    }

    public String getBodyHtml() {
        return bodyHtml;
    }

    public String getEditedBy() {
        return editedBy;
    }

    public String getChangeNote() {
        return changeNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
