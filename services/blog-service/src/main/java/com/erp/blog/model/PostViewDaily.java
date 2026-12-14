// PostViewDaily: per-day counters — "most read" without a full event store.
package com.erp.blog.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "blog_post_views")
public class PostViewDaily {

    @Id
    private String id;

    @Column(name = "post_id", nullable = false)
    private String postId;

    @Column(name = "view_date", nullable = false)
    private LocalDate viewDate;

    @Column(nullable = false)
    private long views;

    protected PostViewDaily() {
    }

    public PostViewDaily(String postId, LocalDate viewDate) {
        this.id = postId + ":" + viewDate;
        this.postId = postId;
        this.viewDate = viewDate;
    }

    public String getId() {
        return id;
    }

    public String getPostId() {
        return postId;
    }

    public LocalDate getViewDate() {
        return viewDate;
    }

    public long getViews() {
        return views;
    }

    public void increment() {
        this.views += 1;
    }
}