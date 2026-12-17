package com.apac.claims.claim;

import com.apac.claims.common.NotFoundException;
import com.apac.claims.messaging.ClaimEvent;
import com.apac.claims.messaging.Outbox;
import com.apac.claims.security.Actor;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Use cases. Each command changes the claim, adds a history entry and stores an outbox
 * event in ONE database transaction, so the three can never disagree.
 */
@Service
@Transactional
public class ClaimService {

    public enum StaffFilter { UNASSIGNED, MINE, OPEN, CLOSED }

    private static final boolean VISIBLE = true;
    private static final boolean INTERNAL = false;

    private final ClaimRepository claims;
    private final ClaimActivityRepository activities;
    private final Outbox outbox;

    public ClaimService(ClaimRepository claims, ClaimActivityRepository activities, Outbox outbox) {
        this.claims = claims;
        this.activities = activities;
        this.outbox = outbox;
    }

    // ---- claimant

    public ClaimViews.ForClaimant submit(Actor claimant, ClaimRequests.Submit r) {
        Claim claim = claims.save(Claim.submit(claimant.username(), r.type(), r.market(), r.policyNumber(),
                r.incidentDate(), r.description(), r.estimatedAmount()));
        record(claim, claimant, "SUBMITTED", "Claim submitted", VISIBLE);
        outbox.add(ClaimEvent.Type.CLAIM_SUBMITTED, claim);
        return claimantView(claim);
    }

    @Transactional(readOnly = true)
    public List<ClaimViews.ForClaimant> myClaims(Actor claimant) {
        return claims.findByClaimantOrderByCreatedAtDesc(claimant.username()).stream()
                .map(c -> ClaimViews.ForClaimant.of(c, List.of())).toList();
    }

    @Transactional(readOnly = true)
    public ClaimViews.ForClaimant myClaim(Actor claimant, UUID id) {
        return claimantView(ownClaim(claimant, id));
    }

    public ClaimViews.ForClaimant provideInformation(Actor claimant, UUID id, String answer) {
        Claim claim = ownClaim(claimant, id);
        claim.provideInformation();
        record(claim, claimant, "INFORMATION_PROVIDED", answer, VISIBLE);
        outbox.add(ClaimEvent.Type.INFORMATION_PROVIDED, claim);
        return claimantView(claim);
    }

    // ---- staff

    @Transactional(readOnly = true)
    public ClaimViews.StaffPage search(Actor staff, StaffFilter filter, int page, int size) {
        // Oldest first: the longest-waiting claim is the next one to work on.
        PageRequest request = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100), Sort.by("createdAt"));
        Page<Claim> found = switch (filter) {
            case UNASSIGNED -> claims.findByMarketInAndStatusIn(
                    staff.markets(), List.of(ClaimStatus.SUBMITTED), request);
            case MINE -> claims.findByMarketInAndStatusInAndAssignedOfficer(
                    staff.markets(), ClaimStatus.open(), staff.username(), request);
            case OPEN -> claims.findByMarketInAndStatusIn(staff.markets(), ClaimStatus.open(), request);
            case CLOSED -> claims.findByMarketInAndStatusIn(staff.markets(), ClaimStatus.closed(), request);
        };
        return new ClaimViews.StaffPage(
                found.map(c -> ClaimViews.ForStaff.of(c, List.of())).getContent(),
                found.getTotalElements(), found.getNumber(), found.getSize());
    }

    @Transactional(readOnly = true)
    public ClaimViews.ForStaff staffClaim(Actor staff, UUID id) {
        return staffView(teamClaim(staff, id));
    }

    public ClaimViews.ForStaff pickUp(Actor staff, UUID id) {
        return act(staff, id, c -> c.pickUp(staff),
                "PICKED_UP", "A claims officer is reviewing the claim", VISIBLE, ClaimEvent.Type.CLAIM_PICKED_UP);
    }

    public ClaimViews.ForStaff requestInformation(Actor staff, UUID id, String question) {
        return act(staff, id, c -> c.requestInformation(staff, question),
                "INFORMATION_REQUESTED", question, VISIBLE, ClaimEvent.Type.INFORMATION_REQUESTED);
    }

    public ClaimViews.ForStaff setReserve(Actor staff, UUID id, ClaimRequests.Amount r) {
        return act(staff, id, c -> c.setReserve(staff, r.amount()),
                "RESERVE_SET", "Reserve set to " + r.amount().toPlainString(), INTERNAL, null);
    }

    public ClaimViews.ForStaff approve(Actor staff, UUID id, ClaimRequests.Amount r) {
        return act(staff, id, c -> c.approve(staff, r.amount()),
                "APPROVED", "Claim approved for " + r.amount().toPlainString(), VISIBLE,
                ClaimEvent.Type.CLAIM_APPROVED);
    }

    public ClaimViews.ForStaff reject(Actor staff, UUID id, String reason) {
        return act(staff, id, c -> c.reject(staff, reason),
                "REJECTED", reason, VISIBLE, ClaimEvent.Type.CLAIM_REJECTED);
    }

    public ClaimViews.ForStaff settle(Actor staff, UUID id) {
        return act(staff, id, c -> c.settle(staff),
                "SETTLED", "Claim settled", VISIBLE, ClaimEvent.Type.CLAIM_SETTLED);
    }

    // ---- shared steps

    private ClaimViews.ForStaff act(Actor staff, UUID id, Consumer<Claim> action, String activityType,
                                    String message, boolean visible, ClaimEvent.Type event) {
        Claim claim = teamClaim(staff, id);
        action.accept(claim);
        record(claim, staff, activityType, message, visible);
        if (event != null) outbox.add(event, claim);
        return staffView(claim);
    }

    /** Someone else's claim looks the same as a missing one, so ids cannot be probed. */
    private Claim ownClaim(Actor claimant, UUID id) {
        return claims.findById(id).filter(c -> c.getClaimant().equals(claimant.username()))
                .orElseThrow(() -> new NotFoundException("Claim not found"));
    }

    private Claim teamClaim(Actor staff, UUID id) {
        return claims.findById(id).filter(c -> staff.markets().contains(c.getMarket()))
                .orElseThrow(() -> new NotFoundException("Claim not found"));
    }

    private void record(Claim claim, Actor actor, String type, String message, boolean visible) {
        activities.save(new ClaimActivity(claim.getId(), actor.username(), type, message, visible));
    }

    private ClaimViews.ForClaimant claimantView(Claim c) {
        return ClaimViews.ForClaimant.of(c, activities.findByClaimIdOrderById(c.getId()));
    }

    private ClaimViews.ForStaff staffView(Claim c) {
        return ClaimViews.ForStaff.of(c, activities.findByClaimIdOrderById(c.getId()));
    }
}
