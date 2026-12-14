// CommentRepository: moderation queues, approved threads and per-hash rate limiting.
package com.erp.blog.repository;

import com.erp.blog.model.Comment;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<Comment, String> {

    Page<Comment> findByStatus(String status, Pageable pageable);

    long countByStatus(String status);

    List<Comment> findByPostIdAndStatusOrderByCreatedAtAsc(String postId, String status);

    long countByPostIdAndStatus(String postId, String status);

    long countByIpHashAndCreatedAtAfter(String ipHash, Instant since);

    List<Comment> findByPostId(String postId);
}
