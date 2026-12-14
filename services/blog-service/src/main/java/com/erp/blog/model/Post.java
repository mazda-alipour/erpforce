// Post: one article with its editorial workflow state, SEO fields and counters.
package com.erp.blog.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "blog_posts")
public class Post {

    public static final String DRAFT = "DRAFT";
    public static final String IN_REVIEW = "IN_REVIEW";
    public static final String CHANGES_REQUESTED = "CHANGES_REQUESTED";
    public static final String APPROVED = "APPROVED";
    public static final String SCHEDULED = "SCHEDULED";
    public static final String PUBLISHED = "PUBLISHED";
    public static final String ARCHIVED = "ARCHIVED";
    public static final Set<String> EDITABLE = Set.of(DRAFT, CHANGES_REQUESTED, IN_REVIEW);

    @Id
    private String id;

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "author_id", nullable = false)
    private String authorId;

    /** STAFF (auto-approved) or CONTRIBUTOR (needs an approved author profile). */
    @Column(name = "author_kind", nullable = false)
    private String authorKind;

    @Column(name = "author_name")
    private String authorName;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String title;

    private String subtitle;

    @Column(length = 600)
    private String excerpt;

    /** Sanitised HTML produced by the WYSIWYG editor (never raw user input). */
    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "body_html", nullable = false)
    private String bodyHtml;

    @Column(name = "cover_image_url")
    private String coverImageUrl;

    /** Mandatory whenever a cover exists — accessibility and SEO requirement. */
    @Column(name = "cover_image_alt")
    private String coverImageAlt;

    @Column(name = "cover_width")
    private Integer coverWidth;

    @Column(name = "cover_height")
    private Integer coverHeight;

    @Column(name = "category_id")
    private String categoryId;

    @Column(nullable = false)
    private String status = DRAFT;

    /** PUBLIC or UNLISTED (reachable by link, kept out of lists/sitemap). */
    @Column(nullable = false)
    private String visibility = "PUBLIC";

    private boolean featured;

    @Column(name = "allow_comments", nullable = false)
    private boolean allowComments = true;

    @Column(name = "reading_minutes")
    private int readingMinutes;

    @Column(name = "view_count", nullable = false)
    private long viewCount;

    @Column(name = "like_count", nullable = false)
    private long likeCount;

    @Column(name = "seo_title")
    private String seoTitle;

    @Column(name = "seo_description", length = 400)
    private String seoDescription;

    @Column(name = "canonical_url")
    private String canonicalUrl;

    @Column(name = "og_image_url")
    private String ogImageUrl;

    @Column(name = "rejection_reason", length = 600)
    private String rejectionReason;

    @Column(name = "scheduled_at")
    private Instant scheduledAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "blog_post_tags",
            joinColumns = @JoinColumn(name = "post_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private Set<Tag> tags = new LinkedHashSet<>();

    @Version
    private long version;

    protected Post() {
    }

    public Post(String tenantId, String authorId, String authorKind, String authorName, String title) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.authorId = authorId;
        this.authorKind = authorKind;
        this.authorName = authorName;
        this.title = title;
        this.slug = "draft-" + this.id.substring(0, 8);
        this.bodyHtml = "";
    }

    public boolean isPublished() {
        return PUBLISHED.equals(status);
    }

    public boolean isIndexable() {
        return isPublished() && "PUBLIC".equals(visibility);
    }

    public boolean isEditable() {
        return EDITABLE.contains(status);
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getAuthorId() {
        return authorId;
    }

    public String getAuthorKind() {
        return authorKind;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getSlug() {
        return slug;
    }

    public String getTitle() {
        return title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public String getExcerpt() {
        return excerpt;
    }

    public String getBodyHtml() {
        return bodyHtml;
    }

    public String getCoverImageUrl() {
        return coverImageUrl;
    }

    public String getCoverImageAlt() {
        return coverImageAlt;
    }

    public Integer getCoverWidth() {
        return coverWidth;
    }

    public Integer getCoverHeight() {
        return coverHeight;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public String getStatus() {
        return status;
    }

    public String getVisibility() {
        return visibility;
    }

    public boolean isFeatured() {
        return featured;
    }

    public boolean isAllowComments() {
        return allowComments;
    }

    public int getReadingMinutes() {
        return readingMinutes;
    }

    public long getViewCount() {
        return viewCount;
    }

    public long getLikeCount() {
        return likeCount;
    }

    public String getSeoTitle() {
        return seoTitle;
    }

    public String getSeoDescription() {
        return seoDescription;
    }

    public String getCanonicalUrl() {
        return canonicalUrl;
    }

    public String getOgImageUrl() {
        return ogImageUrl;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public Instant getScheduledAt() {
        return scheduledAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Set<Tag> getTags() {
        return tags;
    }

    public long getVersion() {
        return version;
    }

    public void updateContent(String title, String subtitle, String excerpt, String bodyHtml,
                              String coverImageUrl, String coverImageAlt, Integer coverWidth,
                              Integer coverHeight, String categoryId, boolean allowComments,
                              int readingMinutes, String seoTitle, String seoDescription,
                              String canonicalUrl, String ogImageUrl) {
        this.title = title;
        this.subtitle = subtitle;
        this.excerpt = excerpt;
        this.bodyHtml = bodyHtml;
        this.coverImageUrl = coverImageUrl;
        this.coverImageAlt = coverImageAlt;
        this.coverWidth = coverWidth;
        this.coverHeight = coverHeight;
        this.categoryId = categoryId;
        this.allowComments = allowComments;
        this.readingMinutes = readingMinutes;
        this.seoTitle = seoTitle;
        this.seoDescription = seoDescription;
        this.canonicalUrl = canonicalUrl;
        this.ogImageUrl = ogImageUrl;
        touch();
    }

    public void setSlug(String slug) {
        this.slug = slug;
        touch();
    }

    public void setStatus(String status) {
        this.status = status;
        touch();
    }

    public void setVisibility(String visibility) {
        this.visibility = visibility;
        touch();
    }

    public void setFeatured(boolean featured) {
        this.featured = featured;
        touch();
    }

    public void setTags(Set<Tag> tags) {
        this.tags = tags;
        touch();
    }

    public void publish(Instant when) {
        this.status = PUBLISHED;
        this.publishedAt = publishedAt == null ? when : publishedAt;
        this.scheduledAt = null;
        this.rejectionReason = null;
        touch();
    }

    public void schedule(Instant when) {
        this.status = SCHEDULED;
        this.scheduledAt = when;
        touch();
    }

    public void requestChanges(String reason) {
        this.status = CHANGES_REQUESTED;
        this.rejectionReason = reason;
        touch();
    }

    public void registerView() {
        this.viewCount += 1;
    }

    public void registerLike() {
        this.likeCount += 1;
    }

    public void touch() {
        this.updatedAt = Instant.now();
    }
}
