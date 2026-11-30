package com.billbridge.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "donor_profiles")
@Getter @Setter @NoArgsConstructor
public class DonorProfile {
    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "anonymous_by_default", nullable = false)
    private boolean anonymousByDefault;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public DonorProfile(UUID userId) {
        this.userId = userId;
    }
}
