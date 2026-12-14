// SlugHistory: old slugs of a post, so a renamed URL answers with a 301 instead of a 404.
package com.erp.blog.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "blog_slug_history")
public class SlugHistory {

    @Id
    private String id;

    @Column(name = "post_id", nullable = false)
    private String postId;

    @Column(name = "old_slug", nullable = false, unique = true)
    private String oldSlug;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected SlugHistory() {
    }

    public SlugHistory(String postId, String oldSlug) {
        this.id = UUID.randomUUID().toString();
        this.postId = postId;
        this.oldSlug = oldSlug;
    }

    public String getId() {
        return id;
    }

    public String getPostId() {
        return postId;
    }

    public String getOldSlug() {
        return oldSlug;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
