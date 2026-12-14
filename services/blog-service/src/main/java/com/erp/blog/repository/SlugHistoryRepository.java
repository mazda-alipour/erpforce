// SlugHistoryRepository: resolves an old slug to its post so we can answer 301.
package com.erp.blog.repository;

import com.erp.blog.model.SlugHistory;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SlugHistoryRepository extends JpaRepository<SlugHistory, String> {

    Optional<SlugHistory> findByOldSlug(String oldSlug);
}
