package com.sentinelx.repository;

import com.sentinelx.entity.Role;
import com.sentinelx.entity.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    Optional<User> findByEmail(String email);
    Optional<User> findByGoogleSubject(String googleSubject);
    boolean existsByEmail(String email);
    List<User> findByEnabledTrueAndRoleInOrderByFullName(List<Role> roles);
}
