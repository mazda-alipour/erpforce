// PostService: the editorial workflow — draft → review → approved → published/archived.
//
// Rules encoded here (single place, so controller and scheduler cannot diverge):
//   * a contributor may edit/submit only their own post;
//   * staff (blog.publish) publish directly, contributors need blog.review approval;
//   * a published post keeps its slug forever (old slugs are recorded for a 301);
//   * every save snapshots a revision, so nothing is ever silently lost.
package com.erp.blog.service;

import com.erp.blog.model.Category;
import com.erp.blog.model.Post;
import com.erp.blog.model.PostRevision;
import com.erp.blog.model.SlugHistory;
import com.erp.blog.model.Tag;
import com.erp.blog.repository.CategoryRepository;
import com.erp.blog.repository.PostRepository;
import com.erp.blog.repository.PostRevisionRepository;
import com.erp.blog.repository.SlugHistoryRepository;
import com.erp.blog.repository.TagRepository;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.ForbiddenException;
import com.erp.shared.exception.NotFoundException;
import com.erp.shared.security.AuthContext;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostService {

    private final PostRepository posts;
    private final PostRevisionRepository revisions;
    private final SlugHistoryRepository slugHistory;
    private final CategoryRepository categories;
    private final TagRepository tags;
    private final SearchService search;
    private final int slugMaxLength;

    public PostService(PostRepository posts, PostRevisionRepository revisions, SlugHistoryRepository slugHistory,
                       CategoryRepository categories, TagRepository tags, SearchService search,
                       @org.springframework.beans.factory.annotation.Value("${erp.blog.slug-max-length:60}")
                       int slugMaxLength) {
        this.posts = posts;
        this.revisions = revisions;
        this.slugHistory = slugHistory;
        this.categories = categories;
        this.tags = tags;
        this.search = search;
        this.slugMaxLength = slugMaxLength;
    }

    /** Everything the author (or an editor) can send when saving a post. */
    public record WriteRequest(String title, String subtitle, String excerpt, String bodyHtml,
                               String coverImageUrl, String coverImageAlt, Integer coverWidth,
                               Integer coverHeight, String categorySlug, List<String> tags,
                               Boolean allowComments, String seoTitle, String seoDescription,
                               String canonicalUrl, String ogImageUrl, String slug, String visibility,
                               Boolean featured, Instant scheduledAt) {
    }

    @Transactional
    public Post create(AuthContext caller, String authorName, String authorKind, WriteRequest request) {
        if (request.title() == null || request.title().isBlank()) {
            throw new BadRequestException("title is required");
        }
        Post post = new Post(caller.tenantId(), caller.userId(), authorKind, authorName, request.title().trim());
        posts.save(post);
        apply(post, caller, request, "ایجاد پیش‌نویس");
        return posts.save(post);
    }

    @Transactional
    public Post update(String postId, AuthContext caller, WriteRequest request, String changeNote) {
        Post post = require(postId);
        requireAuthorOr(post, caller);
        if (post.isPublished() && !canPublish(caller)) {
            throw new ForbiddenException("a published post can only be changed by an editor");
        }
        apply(post, caller, request, changeNote);
        Post saved = posts.save(post);
        search.index(saved);
        return saved;
    }

    @Transactional
    public Post submit(String postId, AuthContext caller) {
        Post post = require(postId);
        requireAuthorOr(post, caller);
        if (!post.isEditable() && !Post.APPROVED.equals(post.getStatus())) {
            throw new BadRequestException("post is not in an editable state: " + post.getStatus());
        }
        if (HtmlSanitizer.toPlainText(post.getBodyHtml()).isEmpty()) {
            throw new BadRequestException("cannot submit an empty post");
        }
        if (canPublish(caller)) {
            return publishNow(post, caller);
        }
        post.setStatus(Post.IN_REVIEW);
        Post saved = posts.save(post);
        snapshot(saved, caller.userId(), "ارسال برای بازبینی");
        return saved;
    }

    /** Editorial decision: approve | reject | request-changes | publish | schedule | unpublish | archive. */
    @Transactional
    public Post decide(String postId, AuthContext caller, String action, String note, Instant scheduledAt) {
        Post post = require(postId);
        if (!canReview(caller) && !canPublish(caller)) {
            throw new ForbiddenException("missing blog.review");
        }
        String normalized = action == null ? "" : action.trim().toLowerCase();
        switch (normalized) {
            case "approve" -> post.setStatus(Post.APPROVED);
            case "reject" -> {
                post.setStatus(Post.CHANGES_REQUESTED);
                post.requestChanges(note == null ? "نیازمند اصلاح" : note);
            }
            case "request-changes" -> post.requestChanges(note == null ? "نیازمند اصلاح" : note);
            case "publish" -> {
                return publishNow(post, caller);
            }
            case "schedule" -> {
                if (scheduledAt == null || scheduledAt.isBefore(Instant.now())) {
                    throw new BadRequestException("scheduledAt must be in the future");
                }
                if (!canPublish(caller)) {
                    throw new ForbiddenException("missing blog.publish");
                }
                post.schedule(scheduledAt);
            }
            case "unpublish" -> {
                post.setStatus(Post.ARCHIVED);
                search.remove(post);
            }
            case "archive" -> {
                post.setStatus(Post.ARCHIVED);
                search.remove(post);
            }
            default -> throw new BadRequestException("unknown action: " + action);
        }
        Post saved = posts.save(post);
        snapshot(saved, caller.userId(), "بازبینی: " + normalized + (note == null ? "" : " — " + note));
        return saved;
    }

    /** Publish now (and index it); the platform also does this from the scheduler. */
    @Transactional
    public Post publishNow(Post post, AuthContext caller) {
        if (post.getSlug() == null || post.getSlug().startsWith("draft-")) {
            post.setSlug(freeSlug(post.getTitle(), post.getId()));
        }
        post.publish(Instant.now());
        Post saved = posts.save(post);
        search.index(saved);
        return saved;
    }

    /** Called by the scheduler and by the ops watchdog. */
    @Transactional
    public int publishDue() {
        List<Post> due = posts.findByStatusAndScheduledAtLessThanEqual(Post.SCHEDULED, Instant.now());
        for (Post post : due) {
            post.publish(Instant.now());
            posts.save(post);
            search.index(post);
        }
        return due.size();
    }

    @Transactional
    public Post registerView(String slug) {
        Post post = publicBySlug(slug).orElseThrow(() -> new NotFoundException("post not found"));
        post.registerView();
        return posts.save(post);
    }

    @Transactional
    public Post registerLike(String slug) {
        Post post = publicBySlug(slug).orElseThrow(() -> new NotFoundException("post not found"));
        post.registerLike();
        return posts.save(post);
    }

    public Post require(String postId) {
        return posts.findById(postId).orElseThrow(() -> new NotFoundException("post not found"));
    }

    public Optional<Post> publicBySlug(String slug) {
        return posts.findBySlug(slug).filter(Post::isIndexable);
    }

    public Optional<String> redirectTargetFor(String oldSlug) {
        return slugHistory.findByOldSlug(oldSlug).flatMap(row -> posts.findById(row.getPostId()))
                .map(Post::getSlug);
    }

    public Page<Post> published(String categorySlug, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50),
                Sort.by(Sort.Direction.DESC, "publishedAt"));
        if (categorySlug == null || categorySlug.isBlank()) {
            return posts.findByStatusAndVisibility(Post.PUBLISHED, "PUBLIC", pageable);
        }
        String categoryId = categories.findBySlug(categorySlug).map(Category::getId).orElse("-");
        return posts.findByStatusAndVisibilityAndCategoryId(Post.PUBLISHED, "PUBLIC", categoryId, pageable);
    }

    public Page<Post> publishedByTag(String tagSlug, int page, int size) {
        String tagId = tags.findBySlug(tagSlug).map(Tag::getId).orElse("-");
        return posts.findByTag(tagId, PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50),
                Sort.by(Sort.Direction.DESC, "publishedAt")));
    }

    public Page<Post> searchFallback(String query, int page, int size) {
        return posts.search(query == null ? "" : query,
                PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50),
                        Sort.by(Sort.Direction.DESC, "publishedAt")));
    }

    /**
     * Elasticsearch hits, resolved back to posts in relevance order. Empty list
     * means "the index had nothing (or is unavailable)" — the caller then falls
     * back to the SQL search above.
     */
    public List<Post> searchViaIndex(String query, int page, int size) {
        return search.search(query, Math.max(0, page), Math.min(Math.max(1, size), 50))
                .map(hits -> {
                    List<String> slugs = hits.stream()
                            .map(hit -> String.valueOf(hit.get("slug")))
                            .filter(slug -> !slug.isBlank() && !"null".equals(slug))
                            .toList();
                    java.util.Map<String, Post> bySlug = posts.findBySlugIn(slugs).stream()
                            .collect(java.util.stream.Collectors.toMap(Post::getSlug, post -> post, (a, b) -> a));
                    return slugs.stream().map(bySlug::get)
                            .filter(java.util.Objects::nonNull)
                            .filter(Post::isIndexable)
                            .toList();
                })
                .orElse(List.of());
    }

    public List<Post> byAuthor(String authorId) {
        return posts.findByAuthorIdOrderByUpdatedAtDesc(authorId);
    }

    public List<PostRevision> revisionHistory(String postId) {
        return revisions.findByPostIdOrderByVersionNoDesc(postId);
    }

    public List<Post> allPublished() {
        return posts.findByStatus(Post.PUBLISHED);
    }

    /** Single post as an author or editor may see it (drafts included); 403 otherwise. */
    public Post requireVisibleTo(String postId, AuthContext caller) {
        Post post = require(postId);
        boolean owner = post.getAuthorId().equals(caller.userId());
        if (!owner && !canReview(caller) && !canAdmin(caller)) {
            throw new ForbiddenException("post belongs to another author");
        }
        return post;
    }

    /** Editorial queue: posts in one workflow state, newest first. */
    public Page<Post> byStatus(String status, int page, int size) {
        return posts.findByStatus(status.toUpperCase(),
                PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50),
                        Sort.by(Sort.Direction.DESC, "updatedAt")));
    }

    public long countByStatus(String status) {
        return posts.countByStatus(status.toUpperCase());
    }

    public boolean canReview(AuthContext caller) {
        return caller.hasPermission("blog.review") || caller.hasPermission("blog.admin");
    }

    public boolean canPublish(AuthContext caller) {
        return caller.hasPermission("blog.publish") || caller.hasPermission("blog.review")
                || caller.hasPermission("blog.admin");
    }

    public boolean canAdmin(AuthContext caller) {
        return caller.hasPermission("blog.admin");
    }

    // ── internals ───────────────────────────────────────────────────────────

    private void apply(Post post, AuthContext caller, WriteRequest request, String changeNote) {
        String body = HtmlSanitizer.sanitize(request.bodyHtml());
        boolean allowComments = request.allowComments() == null
                ? post.isAllowComments() : request.allowComments();
        if (request.slug() != null && !request.slug().isBlank() && !post.isPublished()) {
            String wanted = Slugifier.slugify(request.slug(), slugMaxLength);
            if (!wanted.equals(post.getSlug())) {
                post.setSlug(freeSlug(wanted, post.getId()));
            }
        } else if (post.getSlug() == null || post.getSlug().startsWith("draft-")) {
            post.setSlug(freeSlug(request.title() != null ? request.title() : post.getTitle(), post.getId()));
        }
        String excerpt = request.excerpt();
        if (excerpt == null || excerpt.isBlank()) {
            excerpt = HtmlSanitizer.excerptOf(body, 280);
        }
        post.updateContent(request.title() == null ? post.getTitle() : request.title().trim(),
                request.subtitle(), excerpt, body, request.coverImageUrl(), request.coverImageAlt(),
                request.coverWidth(), request.coverHeight(), resolveCategoryId(request.categorySlug()),
                allowComments,
                HtmlSanitizer.readingMinutes(body), request.seoTitle(),
                request.seoDescription() == null || request.seoDescription().isBlank()
                        ? HtmlSanitizer.excerptOf(body, 160) : request.seoDescription(),
                request.canonicalUrl(), request.ogImageUrl());
        if (request.visibility() != null && !request.visibility().isBlank()) {
            post.setVisibility(request.visibility().toUpperCase());
        }
        if (request.featured() != null) {
            post.setFeatured(request.featured());
        }
        post.setTags(resolveTags(request.tags()));
        posts.save(post);
        snapshot(post, caller.userId(), changeNote);
    }

    private void snapshot(Post post, String editorId, String changeNote) {
        int version = revisions.findByPostIdOrderByVersionNoDesc(post.getId()).size() + 1;
        revisions.save(new PostRevision(post.getId(), version, post.getTitle(), post.getBodyHtml(),
                editorId, changeNote));
    }

    private String freeSlug(String title, String postId) {
        String candidate = Slugifier.unique(title, slugMaxLength, slug -> {
            Optional<Post> existing = posts.findBySlug(slug);
            return existing.isPresent() && !existing.get().getId().equals(postId);
        });
        // remember the slug we are leaving behind, so the old URL can 301
        Post current = posts.findById(postId).orElse(null);
        if (current != null && current.getSlug() != null && !current.getSlug().equals(candidate)
                && !current.getSlug().startsWith("draft-")) {
            slugHistory.save(new SlugHistory(postId, current.getSlug()));
        }
        return candidate;
    }

    private String resolveCategoryId(String categorySlug) {
        if (categorySlug == null || categorySlug.isBlank()) {
            return null;
        }
        return categories.findBySlug(categorySlug).map(Category::getId)
                .orElseThrow(() -> new BadRequestException("unknown category: " + categorySlug));
    }

    private Set<Tag> resolveTags(List<String> slugs) {
        Set<Tag> resolved = new LinkedHashSet<>();
        if (slugs == null) {
            return resolved;
        }
        for (String raw : slugs) {
            String slug = Slugifier.slugify(raw, 40);
            Tag tag = tags.findBySlug(slug).orElseGet(() -> tags.save(new Tag(slug, raw.trim())));
            resolved.add(tag);
        }
        return resolved;
    }

    private void requireAuthorOr(Post post, AuthContext caller) {
        boolean owner = post.getAuthorId().equals(caller.userId());
        if (!owner && !canReview(caller) && !canAdmin(caller)) {
            throw new ForbiddenException("post belongs to another author");
        }
    }
}
