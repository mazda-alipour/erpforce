// UserRepositoryJpaTest: persistence and uniqueness of login identifiers on a real H2 schema.
package com.erp.auth.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.erp.auth.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
class UserRepositoryJpaTest {

    @Autowired
    private UserRepository users;

    @Test
    void findsUserByPhone() {
        User user = new User("tenant-1", "ali");
        user.linkPhone("09123456789");
        users.save(user);
        assertThat(users.findByPhone("09123456789")).isPresent();
    }

    @Test
    void rejectsDuplicatePhone() {
        User first = new User("tenant-1", "a");
        first.linkPhone("09111111111");
        users.saveAndFlush(first);
        User second = new User("tenant-2", "b");
        second.linkPhone("09111111111");
        assertThatThrownBy(() -> users.saveAndFlush(second))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
