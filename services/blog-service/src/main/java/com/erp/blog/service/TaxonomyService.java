// TaxonomyService: categories and tags (admin-managed), with slugs for the public URLs.
package com.erp.blog.service;

import com.erp.blog.model.Category;
import com.erp.blog.model.Tag;
import com.erp.blog.repository.CategoryRepository;
import com.erp.blog.repository.TagRepository;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.ConflictException;
import com.erp.shared.exception.ForbiddenException;
import com.erp.shared.exception.NotFoundException;
import com.erp.shared.security.AuthContext;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaxonomyService {

    private final CategoryRepository categories;
    private final TagRepository tags;
    private final PostService posts;

    public TaxonomyService(CategoryRepository categories, TagRepository tags, PostService posts) {
        this.categories = categories;
        this.tags = tags;
        this.posts = posts;
    }

    public List<Category> categories() {
        return categories.findAllByOrderBySortOrderAsc();
    }

    /** Post stores a category id; views and URLs need its slug. Null when uncategorised. */
    public String categorySlug(String categoryId) {
        if (categoryId == null || categoryId.isBlank()) {
            return null;
        }
        return categories.findById(categoryId).map(Category::getSlug).orElse(null);
    }

    @Transactional
    public Category createCategory(AuthContext caller, String name, String description, int sortOrder) {
        requireAdmin(caller);
        String slug = Slugifier.slugify(name, 50);
        if (categories.findBySlug(slug).isPresent()) {
            throw new ConflictException("category already exists: " + slug);
        }
        return categories.save(new Category(slug, name.trim(), description, sortOrder));
    }

    @Transactional
    public Category updateCategory(AuthContext caller, String slug, String name, String description, int sortOrder) {
        requireAdmin(caller);
        Category category = categories.findBySlug(slug)
                .orElseThrow(() -> new NotFoundException("category not found"));
        category.update(name, description, sortOrder);
        return categories.save(category);
    }

    public List<Tag> tags() {
        return tags.findAllByOrderByNameAsc();
    }

    @Transactional
    public Tag createTag(AuthContext caller, String name) {
        requireAdmin(caller);
        if (name == null || name.isBlank()) {
            throw new BadRequestException("tag name required");
        }
        String slug = Slugifier.slugify(name, 40);
        return tags.findBySlug(slug).orElseGet(() -> tags.save(new Tag(slug, name.trim())));
    }

    @Transactional
    public void deleteTag(AuthContext caller, String slug) {
        requireAdmin(caller);
        Tag tag = tags.findBySlug(slug).orElseThrow(() -> new NotFoundException("tag not found"));
        tags.delete(tag);
    }

    /** Tag pages with fewer posts than the threshold should not be indexed (thin content). */
    public long publishedCount(String tagSlug) {
        if (tags.findBySlug(tagSlug).isEmpty()) {
            return 0L;
        }
        return posts.publishedByTag(tagSlug, 0, 1).getTotalElements();
    }

    private void requireAdmin(AuthContext caller) {
        if (!posts.canAdmin(caller)) {
            throw new ForbiddenException("missing blog.admin");
        }
    }
}
