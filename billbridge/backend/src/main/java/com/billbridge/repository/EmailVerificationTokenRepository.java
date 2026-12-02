package com.billbridge.repository;

import com.billbridge.entity.EmailVerificationToken;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, UUID> {
    @EntityGraph(attributePaths = {"user"})
    Optional<EmailVerificationToken> findByTokenHash(String tokenHash);
}
