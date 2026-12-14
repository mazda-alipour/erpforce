// TagRepository: tags, looked up by slug.
package com.erp.blog.repository;

import com.erp.blog.model.Tag;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TagRepository extends JpaRepository<Tag, String> {

    Optional<Tag> findBySlug(String slug);

    List<Tag> findAllByOrderByNameAsc();
}
