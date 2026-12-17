package com.apac.claims.claim;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Response bodies. Claimants and staff get different types on purpose: the reserve, the
 * approver and internal history must never reach a claimant, so they do not exist on the claimant view.
 */
public final class ClaimViews {
    private ClaimViews() { }

    public record Activity(Instant at, String actor, String type, String message) {
        static Activity forStaff(ClaimActivity a) {
            return new Activity(a.getOccurredAt(), a.getActor(), a.getType(), a.getMessage());
        }

        /** Officers are not named to claimants. */
        static Activity forClaimant(ClaimActivity a, String claimant) {
            String who = a.getActor().equals(claimant) ? "You" : "Claims team";
            return new Activity(a.getOccurredAt(), who, a.getType(), a.getMessage());
        }
    }

    public record ForClaimant(
            UUID id, String reference, ClaimType type, Market market, String currency, String policyNumber,
            LocalDate incidentDate, String description, BigDecimal estimatedAmount, BigDecimal approvedAmount,
            ClaimStatus status, String openQuestion, String rejectionReason,
            Instant createdAt, Instant updatedAt, List<Activity> history) {

        static ForClaimant of(Claim c, List<ClaimActivity> history) {
            return new ForClaimant(c.getId(), c.getReference(), c.getType(), c.getMarket(),
                    c.getMarket().currency(), c.getPolicyNumber(), c.getIncidentDate(), c.getDescription(),
                    c.getEstimatedAmount(), c.getApprovedAmount(), c.getStatus(), c.getOpenQuestion(),
                    c.getRejectionReason(), c.getCreatedAt(), c.getUpdatedAt(),
                    history.stream().filter(ClaimActivity::isVisibleToClaimant)
                            .map(a -> Activity.forClaimant(a, c.getClaimant())).toList());
        }
    }

    public record ForStaff(
            UUID id, String reference, String claimant, ClaimType type, Market market, String currency,
            String policyNumber, LocalDate incidentDate, String description, BigDecimal estimatedAmount,
            BigDecimal reserveAmount, BigDecimal approvedAmount, String approvedBy, BigDecimal exposure,
            BigDecimal officerAuthority, boolean needsManager, ClaimStatus status, String assignedOfficer, String openQuestion,
            String rejectionReason, Instant createdAt, Instant updatedAt, List<Activity> history) {

        static ForStaff of(Claim c, List<ClaimActivity> history) {
            return new ForStaff(c.getId(), c.getReference(), c.getClaimant(), c.getType(), c.getMarket(),
                    c.getMarket().currency(), c.getPolicyNumber(), c.getIncidentDate(), c.getDescription(),
                    c.getEstimatedAmount(), c.getReserveAmount(), c.getApprovedAmount(), c.getApprovedBy(), c.exposure(),
                    c.getMarket().officerAuthority(), c.needsManager(), c.getStatus(), c.getAssignedOfficer(),
                    c.getOpenQuestion(), c.getRejectionReason(), c.getCreatedAt(), c.getUpdatedAt(),
                    history.stream().map(Activity::forStaff).toList());
        }
    }

    public record StaffPage(List<ForStaff> items, long total, int page, int size) { }
}
