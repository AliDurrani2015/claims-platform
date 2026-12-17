package com.apac.claims.claim;

import com.apac.claims.common.ConflictException;
import com.apac.claims.common.NotAllowedException;
import com.apac.claims.security.Actor;
import com.apac.claims.security.Actor.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * The aggregate root. There are no setters: state only changes through the business
 * actions below, so an invalid claim cannot be created from a controller or service.
 */
@Entity
public class Claim {

    @Id
    private UUID id;
    private String reference;
    private String claimant;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    private ClaimType type;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    private Market market;
    private String policyNumber;
    private LocalDate incidentDate;
    @Column(length = 2000)
    private String description;
    private BigDecimal estimatedAmount;
    private BigDecimal reserveAmount;
    private BigDecimal approvedAmount;
    private String approvedBy;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    private ClaimStatus status;
    private String assignedOfficer;
    @Column(length = 1000)
    private String openQuestion;
    @Column(length = 1000)
    private String rejectionReason;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant decidedAt;
    /** Optimistic lock: two officers acting on the same claim cannot both win. */
    @Version
    private Long version;

    protected Claim() { }

    public static Claim submit(String claimant, ClaimType type, Market market, String policyNumber,
                               LocalDate incidentDate, String description, BigDecimal estimatedAmount) {
        Claim c = new Claim();
        c.id = UUID.randomUUID();
        c.reference = market + "-" + c.id.toString().substring(0, 8).toUpperCase();
        c.claimant = claimant;
        c.type = type;
        c.market = market;
        c.policyNumber = policyNumber;
        c.incidentDate = incidentDate;
        c.description = description;
        c.estimatedAmount = estimatedAmount;
        c.status = ClaimStatus.SUBMITTED;
        c.createdAt = Instant.now();
        c.updatedAt = c.createdAt;
        return c;
    }

    public void pickUp(Actor officer) {
        // Checked explicitly: an answered question also returns a claim to UNDER_REVIEW,
        // but picking up is only for claims that nobody owns yet.
        if (status != ClaimStatus.SUBMITTED) {
            throw new ConflictException("Claim " + reference + " has already been picked up by " + assignedOfficer);
        }
        moveTo(ClaimStatus.UNDER_REVIEW);
        assignedOfficer = officer.username();
    }

    public void requestInformation(Actor actor, String question) {
        requireHandler(actor);
        moveTo(ClaimStatus.INFORMATION_REQUESTED);
        openQuestion = question;
    }

    public void provideInformation() {
        if (status != ClaimStatus.INFORMATION_REQUESTED) {
            throw new ConflictException("No information has been requested for claim " + reference);
        }
        moveTo(ClaimStatus.UNDER_REVIEW);
        openQuestion = null;
    }

    /** The reserve is what we expect to pay. It replaces the claimant's own estimate in exposure. */
    public void setReserve(Actor actor, BigDecimal amount) {
        requireHandler(actor);
        if (status != ClaimStatus.UNDER_REVIEW && status != ClaimStatus.INFORMATION_REQUESTED) {
            throw new ConflictException("The reserve can only change while a claim is being assessed");
        }
        reserveAmount = amount;
        updatedAt = Instant.now();
    }

    public void approve(Actor actor, BigDecimal amount) {
        requireHandler(actor);
        if (!actor.isManager() && amount.compareTo(market.officerAuthority()) > 0) {
            throw new NotAllowedException("Amount is above the officer limit of " + market.currency() + " "
                    + market.officerAuthority().toPlainString() + ". A manager must approve it.");
        }
        moveTo(ClaimStatus.APPROVED);
        approvedAmount = amount;
        approvedBy = actor.username();
        decidedAt = updatedAt;
    }

    public void reject(Actor actor, String reason) {
        requireHandler(actor);
        moveTo(ClaimStatus.REJECTED);
        rejectionReason = reason;
        decidedAt = updatedAt;
    }

    /**
     * Maker-checker: whoever approved the payment cannot also settle it. Any other officer of
     * this market, or a manager, may do so; it does not have to be the assigned officer.
     */
    public void settle(Actor actor) {
        if (actor.role() == Role.CLAIMANT || !actor.markets().contains(market)) {
            throw new NotAllowedException("Only an officer of this market or a manager can settle claim " + reference);
        }
        if (actor.username().equals(approvedBy)) {
            throw new NotAllowedException("You approved this claim, so someone else must settle it.");
        }
        moveTo(ClaimStatus.SETTLED);
    }

    /** Best current figure for what this claim will cost; zero once it is closed. */
    public BigDecimal exposure() {
        if (!status.isOpen()) return BigDecimal.ZERO;
        if (approvedAmount != null) return approvedAmount;
        return reserveAmount != null ? reserveAmount : estimatedAmount;
    }

    public boolean needsManager() {
        return status.isOpen() && status != ClaimStatus.APPROVED
                && exposure().compareTo(market.officerAuthority()) > 0;
    }

    private void requireHandler(Actor actor) {
        if (!actor.isManager() && !actor.username().equals(assignedOfficer)) {
            throw new NotAllowedException("Only the assigned officer or a manager can act on claim " + reference);
        }
    }

    private void moveTo(ClaimStatus target) {
        if (!status.canMoveTo(target)) {
            throw new ConflictException("Claim " + reference + " cannot move from " + status + " to " + target);
        }
        status = target;
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getReference() { return reference; }
    public String getClaimant() { return claimant; }
    public ClaimType getType() { return type; }
    public Market getMarket() { return market; }
    public String getPolicyNumber() { return policyNumber; }
    public LocalDate getIncidentDate() { return incidentDate; }
    public String getDescription() { return description; }
    public BigDecimal getEstimatedAmount() { return estimatedAmount; }
    public BigDecimal getReserveAmount() { return reserveAmount; }
    public BigDecimal getApprovedAmount() { return approvedAmount; }
    public String getApprovedBy() { return approvedBy; }
    public ClaimStatus getStatus() { return status; }
    public String getAssignedOfficer() { return assignedOfficer; }
    public String getOpenQuestion() { return openQuestion; }
    public String getRejectionReason() { return rejectionReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getDecidedAt() { return decidedAt; }
}
