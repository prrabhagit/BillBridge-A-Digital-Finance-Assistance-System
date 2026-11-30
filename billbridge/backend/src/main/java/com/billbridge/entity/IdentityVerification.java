package com.billbridge.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/** The raw ID number is never persisted: only a keyed HMAC (duplicate detection) and the last characters. */
@Entity
@Table(name = "identity_verifications")
@Getter @Setter @NoArgsConstructor
public class IdentityVerification {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "country_code", nullable = false, length = 2)
    private String countryCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "id_type", nullable = false, length = 30)
    private IdType idType;

    @Column(name = "id_number_hmac", nullable = false, length = 64)
    private String idNumberHmac;

    @Column(name = "id_number_last4", nullable = false, length = 8)
    private String idNumberLast4;

    @Column(name = "full_name_on_id", nullable = false, length = 160)
    private String fullNameOnId;

    @Column(name = "document_storage_key", nullable = false, length = 255)
    private String documentStorageKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private IdentityReviewStatus status = IdentityReviewStatus.PENDING;

    @Column(nullable = false, length = 40)
    private String provider = "MANUAL_REVIEW";

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}