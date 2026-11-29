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
@Table(name = "applicant_profiles")
@Getter @Setter @NoArgsConstructor
public class ApplicantProfile {
    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "share_story_consent", nullable = false)
    private boolean shareStoryConsent;

    @Column(name = "public_region_visible", nullable = false)
    private boolean publicRegionVisible = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public ApplicantProfile(UUID userId) {
        this.userId = userId;
    }
}
