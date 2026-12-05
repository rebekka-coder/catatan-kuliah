package org.delcom.ifs25011springbootcatatankuliah.domain.port;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;

import java.util.List;
import java.util.Optional;

public interface UserRepository {

    Optional<User> findById(Long id);

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findByUsernameOrEmail(String identifier);

    List<User> findAllOrderByCreatedAtDesc();

    User save(User user);

    User update(User user);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    long count();
}
