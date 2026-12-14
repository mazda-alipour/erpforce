// PostRevisionRepository: version history of a post, newest first.
package com.erp.blog.repository;

import com.erp.blog.model.PostRevision;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostRevisionRepository extends JpaRepository<PostRevision, String> {

    List<PostRevision> findByPostIdOrderByVersionNoDesc(String postId);
}
