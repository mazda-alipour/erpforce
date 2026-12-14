// AuthorProfileRepository: who may write, and who is still waiting for approval.
package com.erp.blog.repository;

import com.erp.blog.model.AuthorProfile;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthorProfileRepository extends JpaRepository<AuthorProfile, String> {

    Optional<AuthorProfile> findByUserId(String userId);

    List<AuthorProfile> findByStatusOrderByCreatedAtAsc(String status);

    List<AuthorProfile> findAllByOrderByCreatedAtAsc();
}
