package com.billbridge.entity;

import com.billbridge.bill.BillStateMachine;
import com.billbridge.exception.ApiException;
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
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "bills")
@Getter @Setter @NoArgsConstructor
public class Bill {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "applicant_id")
    private User applicant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "story_public", nullable = false)
    private boolean storyPublic;

    @Column(name = "amount_requested", nullable = false, precision = 19, scale = 4)
    private BigDecimal amountRequested;

    @Column(name = "amount_funded", nullable = false, precision = 19, scale = 4)
    private BigDecimal amountFunded = BigDecimal.ZERO;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "country_code", nullable = false, length = 2)
    private String countryCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id")
    private Region region;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_destination_id")
    private PaymentDestination paymentDestination;

    /** No public setter: every change goes through {@link #transitionTo(BillStatus)}. */
    @Setter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BillStatus status = BillStatus.PENDING_VERIFICATION;

    @Column(name = "priority_score", nullable = false, precision = 8, scale = 5)
    private BigDecimal priorityScore = BigDecimal.ZERO;

    @Version
    private long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public void transitionTo(BillStatus target) {
        if (!BillStateMachine.canTransition(status, target)) {
            throw ApiException.conflict("INVALID_STATE_TRANSITION",
                    "A bill cannot move from " + status + " to " + target);
        }
        this.status = target;
    }

    public BigDecimal remaining() {
        return amountRequested.subtract(amountFunded);
    }
}
