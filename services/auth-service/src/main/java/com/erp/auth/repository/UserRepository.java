// UserRepository: persistence for users with lookup by login identifiers.
package com.erp.auth.repository;

import com.erp.auth.model.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, String> {

    Optional<User> findByPhone(String phone);

    Optional<User> findByGoogleSubject(String googleSubject);

    Optional<User> findByEmail(String email);

    List<User> findByTenantId(String tenantId);
}
