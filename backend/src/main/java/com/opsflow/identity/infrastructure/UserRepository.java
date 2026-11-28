package com.opsflow.identity.infrastructure;

import com.opsflow.identity.domain.User;
import com.opsflow.identity.domain.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findFirstByRoleAndActiveTrueOrderByCreatedAtAsc(UserRole role);
}
