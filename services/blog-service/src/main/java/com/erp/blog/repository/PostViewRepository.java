// PostViewRepository: daily view counters.
package com.erp.blog.repository;

import com.erp.blog.model.PostViewDaily;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostViewRepository extends JpaRepository<PostViewDaily, String> {

    Optional<PostViewDaily> findByPostIdAndViewDate(String postId, LocalDate viewDate);

    List<PostViewDaily> findByPostId(String postId);
}
