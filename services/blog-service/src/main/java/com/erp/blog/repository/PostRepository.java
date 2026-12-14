// PostRepository: post lookups by slug/status/category/tag plus free-text fallback search.
package com.erp.blog.repository;

import com.erp.blog.model.Post;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<Post, String> {

    Optional<Post> findBySlug(String slug);

    List<Post> findBySlugIn(java.util.Collection<String> slugs);

    List<Post> findByStatusAndScheduledAtLessThanEqual(String status, Instant now);

    Page<Post> findByStatusAndVisibility(String status, String visibility, Pageable pageable);

    Page<Post> findByStatusAndVisibilityAndCategoryId(String status, String visibility, String categoryId,
                                                      Pageable pageable);

    List<Post> findByAuthorIdOrderByUpdatedAtDesc(String authorId);

    List<Post> findByStatus(String status);

    Page<Post> findByStatus(String status, Pageable pageable);

    long countByStatus(String status);

    @Query("select p from Post p where p.status = 'PUBLISHED' and p.visibility = 'PUBLIC' "
            + "and (lower(p.title) like lower(concat('%', :q, '%')) "
            + "or lower(p.subtitle) like lower(concat('%', :q, '%')) "
            + "or lower(p.excerpt) like lower(concat('%', :q, '%')))")
    Page<Post> search(@Param("q") String q, Pageable pageable);

    @Query("select p from Post p join p.tags t where t.id = :tagId and p.status = 'PUBLISHED' "
            + "and p.visibility = 'PUBLIC'")
    Page<Post> findByTag(@Param("tagId") String tagId, Pageable pageable);

    @Query("select count(p) from Post p join p.tags t where t.id = :tagId and p.status = 'PUBLISHED' "
            + "and p.visibility = 'PUBLIC'")
    long countByTag(@Param("tagId") String tagId);
}
