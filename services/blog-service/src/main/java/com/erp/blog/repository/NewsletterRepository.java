// NewsletterRepository: double opt-in list.
package com.erp.blog.repository;

import com.erp.blog.model.NewsletterSubscriber;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NewsletterRepository extends JpaRepository<NewsletterSubscriber, String> {

    Optional<NewsletterSubscriber> findByEmail(String email);

    Optional<NewsletterSubscriber> findByConfirmToken(String confirmToken);

    Page<NewsletterSubscriber> findByStatus(String status, Pageable pageable);

    long countByStatus(String status);

    List<NewsletterSubscriber> findByStatusOrderByCreatedAtDesc(String status);
}
