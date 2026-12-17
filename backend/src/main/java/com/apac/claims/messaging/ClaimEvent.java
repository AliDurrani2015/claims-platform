package com.apac.claims.messaging;

import com.apac.claims.claim.ClaimStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * A fact that already happened, published to other parts of the business.
 * It carries ids and status only: no description or amounts, to keep personal data off the topic.
 */
public record ClaimEvent(UUID eventId, Type type, UUID claimId, String reference, String claimant,
                         String assignedOfficer, ClaimStatus status, Instant occurredAt) {

    public enum Type {
        CLAIM_SUBMITTED, CLAIM_PICKED_UP, INFORMATION_REQUESTED, INFORMATION_PROVIDED,
        CLAIM_APPROVED, CLAIM_REJECTED, CLAIM_SETTLED
    }
}
