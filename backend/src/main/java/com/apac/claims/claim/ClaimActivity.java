package com.apac.claims.claim;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

/** Append-only history of a claim. Internal entries are never sent to the claimant. */
@Entity
public class ClaimActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private UUID claimId;
    private Instant occurredAt;
    private String actor;
    private String type;
    @Column(length = 2000)
    private String message;
    private boolean visibleToClaimant;

    protected ClaimActivity() { }

    public ClaimActivity(UUID claimId, String actor, String type, String message, boolean visibleToClaimant) {
        this.claimId = claimId;
        this.occurredAt = Instant.now();
        this.actor = actor;
        this.type = type;
        this.message = message;
        this.visibleToClaimant = visibleToClaimant;
    }

    public Instant getOccurredAt() { return occurredAt; }
    public String getActor() { return actor; }
    public String getType() { return type; }
    public String getMessage() { return message; }
    public boolean isVisibleToClaimant() { return visibleToClaimant; }
}
