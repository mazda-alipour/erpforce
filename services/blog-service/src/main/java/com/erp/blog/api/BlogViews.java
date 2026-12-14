// BlogViews: the wire shapes of the blog API, one place so every controller agrees.
//
// PostView carries the body (single-post pages); PostCardView is the list/search
// shape (no body, cheap pages). Everything else is a direct projection of a model.
package com.erp.blog.api;

import com.erp.blog.model.AuthorProfile;
import com.erp.blog.model.Category;
import com.erp.blog.model.Comment;
import com.erp.blog.model.NewsletterSubscriber;
import com.erp.blog.model.Post;
import com.erp.blog.model.PostRevision;
import com.erp.blog.model.Tag;
import java.time.Instant;
import java.util.List;

public final class BlogViews {

    private BlogViews() {
    }

    /** Full post: single article page, editing screen and preview. */
    public record PostView(String id, String slug, String title, String subtitle, String excerpt,
                           String bodyHtml, String coverImageUrl, String coverImageAlt, Integer coverWidth,
                           Integer coverHeight, String categorySlug, List<TagView> tags, String authorName,
                           String status, String visibility, boolean featured, boolean allowComments,
                           int readingMinutes, long viewCount, long likeCount, String seoTitle,
                           String seoDescription, String canonicalUrl, String ogImageUrl,
                           String rejectionReason, Instant scheduledAt, Instant publishedAt,
                           Instant createdAt, Instant updatedAt) {
        public static PostView of(Post post, String categorySlug) {
            return new PostView(post.getId(), post.getSlug(), post.getTitle(), post.getSubtitle(),
                    post.getExcerpt(), post.getBodyHtml(), post.getCoverImageUrl(), post.getCoverImageAlt(),
                    post.getCoverWidth(), post.getCoverHeight(), categorySlug,
                    post.getTags().stream().map(TagView::of).toList(), post.getAuthorName(), post.getStatus(),
                    post.getVisibility(), post.isFeatured(), post.isAllowComments(), post.getReadingMinutes(),
                    post.getViewCount(), post.getLikeCount(), post.getSeoTitle(), post.getSeoDescription(),
                    post.getCanonicalUrl(), post.getOgImageUrl(), post.getRejectionReason(),
                    post.getScheduledAt(), post.getPublishedAt(), post.getCreatedAt(), post.getUpdatedAt());
        }
    }

    /** List/search shape: no body, only the fields a card renders. */
    public record PostCardView(String slug, String title, String excerpt, String coverImageUrl,
                               String coverImageAlt, String categorySlug, List<TagView> tags, String authorName,
                               boolean featured, int readingMinutes, long viewCount, long likeCount,
                               Instant publishedAt, Instant updatedAt) {
        public static PostCardView of(Post post, String categorySlug) {
            return new PostCardView(post.getSlug(), post.getTitle(), post.getExcerpt(), post.getCoverImageUrl(),
                    post.getCoverImageAlt(), categorySlug, post.getTags().stream().map(TagView::of).toList(),
                    post.getAuthorName(), post.isFeatured(), post.getReadingMinutes(), post.getViewCount(),
                    post.getLikeCount(), post.getPublishedAt(), post.getUpdatedAt());
        }
    }

    public record TagView(String slug, String name) {
        public static TagView of(Tag tag) {
            return new TagView(tag.getSlug(), tag.getName());
        }
    }

    public record CategoryView(String slug, String name, String description, int sortOrder) {
        public static CategoryView of(Category category) {
            return new CategoryView(category.getSlug(), category.getName(), category.getDescription(),
                    category.getSortOrder());
        }
    }

    public record CommentView(String id, String parentId, String authorName, String body, Instant createdAt) {
        public static CommentView of(Comment comment) {
            return new CommentView(comment.getId(), comment.getParentId(), comment.getAuthorName(),
                    comment.getBody(), comment.getCreatedAt());
        }
    }

    /** Moderation shape: adds the private fields the public never sees. */
    public record ModeratedCommentView(String id, String postId, String parentId, String authorName,
                                       String authorEmail, String body, String status, Instant createdAt,
                                       Instant moderatedAt) {
        public static ModeratedCommentView of(Comment comment) {
            return new ModeratedCommentView(comment.getId(), comment.getPostId(), comment.getParentId(),
                    comment.getAuthorName(), comment.getAuthorEmail(), comment.getBody(), comment.getStatus(),
                    comment.getCreatedAt(), comment.getModeratedAt());
        }
    }

    public record AuthorView(String userId, String kind, String status, String displayName, String bio,
                             String avatarUrl, String jobTitle, String websiteUrl, String twitterHandle,
                             String linkedinUrl, Instant approvedAt) {
        public static AuthorView of(AuthorProfile profile) {
            return new AuthorView(profile.getUserId(), profile.getKind(), profile.getStatus(),
                    profile.getDisplayName(), profile.getBio(), profile.getAvatarUrl(), profile.getJobTitle(),
                    profile.getWebsiteUrl(), profile.getTwitterHandle(), profile.getLinkedinUrl(),
                    profile.getApprovedAt());
        }
    }

    public record RevisionView(int versionNo, String title, String bodyHtml, String editedBy,
                               String changeNote, Instant createdAt) {
        public static RevisionView of(PostRevision revision) {
            return new RevisionView(revision.getVersionNo(), revision.getTitle(), revision.getBodyHtml(),
                    revision.getEditedBy(), revision.getChangeNote(), revision.getCreatedAt());
        }
    }

    public record SubscriberView(String email, String status, Instant createdAt, Instant confirmedAt) {
        public static SubscriberView of(NewsletterSubscriber subscriber) {
            return new SubscriberView(subscriber.getEmail(), subscriber.getStatus(), subscriber.getCreatedAt(),
                    subscriber.getConfirmedAt());
        }
    }
}
