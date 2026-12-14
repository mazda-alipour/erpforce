// Tag: free-form topic label; powers tag pages, related posts and search facets.
package com.erp.blog.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "blog_tags")
public class Tag {

    @Id
    private String id;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String name;

    protected Tag() {
    }

    public Tag(String slug, String name) {
        this.id = UUID.randomUUID().toString();
        this.slug = slug;
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public String getName() {
        return name;
    }

    public void rename(String name, String slug) {
        this.name = name;
        this.slug = slug;
    }
}
