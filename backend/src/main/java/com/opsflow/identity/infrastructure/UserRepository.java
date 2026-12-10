package com.opsflow.identity.infrastructure;

import com.opsflow.identity.domain.User;
import com.opsflow.identity.domain.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findFirstByRoleAndActiveTrueOrderByCreatedAtAsc(UserRole role);
}
