package com.billbridge.repository;

import com.billbridge.entity.RoleName;
import com.billbridge.entity.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

    @EntityGraph(attributePaths = {"roles", "region"})
    Optional<User> findWithDetailsByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = {"roles", "region"})
    Optional<User> findWithDetailsById(UUID id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRoles_Name(RoleName name);
}
