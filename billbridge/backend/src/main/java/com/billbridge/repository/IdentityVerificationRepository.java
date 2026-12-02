package com.billbridge.repository;

import com.billbridge.entity.IdType;
import com.billbridge.entity.IdentityReviewStatus;
import com.billbridge.entity.IdentityVerification;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdentityVerificationRepository extends JpaRepository<IdentityVerification, UUID> {

    @EntityGraph(attributePaths = {"user"})
    Optional<IdentityVerification> findWithUserById(UUID id);

    Optional<IdentityVerification> findFirstByUser_IdOrderByCreatedAtDesc(UUID userId);

    @EntityGraph(attributePaths = {"user"})
    Page<IdentityVerification> findByStatus(IdentityReviewStatus status, Pageable pageable);

    boolean existsByCountryCodeAndIdTypeAndIdNumberHmacAndStatus(
            String countryCode, IdType idType, String idNumberHmac, IdentityReviewStatus status);
}
