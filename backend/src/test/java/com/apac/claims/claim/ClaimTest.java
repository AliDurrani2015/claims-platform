package com.apac.claims.claim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.apac.claims.common.ConflictException;
import com.apac.claims.common.NotAllowedException;
import com.apac.claims.security.Actor;
import com.apac.claims.security.Actor.Role;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Business rules, tested without Spring or a database. */
class ClaimTest {

    private final Actor officer = new Actor("officer.sg", Role.OFFICER, Market.SG);
    private final Actor other = new Actor("officer2.sg", Role.OFFICER, Market.SG);
    private final Actor otherMarket = new Actor("officer.my", Role.OFFICER, Market.MY);
    private final Actor manager = new Actor("manager", Role.MANAGER, null);

    @Test
    void cannotApproveBeforeSomeoneReviewsIt() {
        assertThatThrownBy(() -> claim().approve(manager, money("100"))).isInstanceOf(ConflictException.class);
    }

    @Test
    void cannotPickUpAClaimThatHasAnOwner() {
        Claim claim = pickedUp();
        assertThatThrownBy(() -> claim.pickUp(other)).isInstanceOf(ConflictException.class);
        assertThat(claim.getAssignedOfficer()).isEqualTo("officer.sg");
    }

    @Test
    void pickUpCannotBeUsedToSkipAnOpenQuestion() {
        Claim claim = pickedUp();
        claim.requestInformation(officer, "Photos?");
        assertThatThrownBy(() -> claim.pickUp(other)).isInstanceOf(ConflictException.class);
    }

    @Test
    void anotherOfficerCannotDecide() {
        assertThatThrownBy(() -> pickedUp().approve(other, money("100"))).isInstanceOf(NotAllowedException.class);
    }

    @Test
    void officerLimitIsInclusiveAndManagersMayExceedIt() {
        Claim atLimit = pickedUp();
        atLimit.approve(officer, money("10000.00"));
        assertThat(atLimit.getStatus()).isEqualTo(ClaimStatus.APPROVED);

        Claim above = pickedUp();
        assertThatThrownBy(() -> above.approve(officer, money("10000.01")))
                .isInstanceOf(NotAllowedException.class);
        assertThat(above.getStatus()).isEqualTo(ClaimStatus.UNDER_REVIEW);
        above.approve(manager, money("10000.01"));
        assertThat(above.getStatus()).isEqualTo(ClaimStatus.APPROVED);
    }

    @Test
    void exposureFollowsTheBestKnownFigure() {
        Claim claim = pickedUp();
        assertThat(claim.exposure()).isEqualByComparingTo("5000");   // claimant's estimate
        claim.setReserve(officer, money("4000"));
        assertThat(claim.exposure()).isEqualByComparingTo("4000");   // our reserve
        claim.approve(officer, money("3500"));
        assertThat(claim.exposure()).isEqualByComparingTo("3500");   // agreed amount
        claim.settle(other);
        assertThat(claim.exposure()).isEqualByComparingTo("0");      // paid, nothing outstanding
    }

    @Test
    void approverCannotSettle() {
        Claim claim = approvedBy(officer);
        assertThat(claim.getApprovedBy()).isEqualTo("officer.sg");
        assertThatThrownBy(() -> claim.settle(officer)).isInstanceOf(NotAllowedException.class)
                .hasMessage("You approved this claim, so someone else must settle it.");
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.APPROVED);
    }

    @Test
    void aManagerWhoApprovedCannotSettleEither() {
        Claim claim = approvedBy(manager);
        assertThatThrownBy(() -> claim.settle(manager)).isInstanceOf(NotAllowedException.class);
        claim.settle(officer); // the assigned officer did not approve it, so may settle
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.SETTLED);
    }

    @Test
    void anotherOfficerOfTheMarketOrAManagerCanSettle() {
        for (Actor second : List.of(other, manager)) {
            Claim claim = approvedBy(officer);
            claim.settle(second);
            assertThat(claim.getStatus()).isEqualTo(ClaimStatus.SETTLED);
        }
    }

    @Test
    void otherMarketsAndClaimantsCannotSettle() {
        for (Actor outsider : List.of(otherMarket, new Actor("alice", Role.CLAIMANT, null))) {
            Claim claim = approvedBy(officer);
            assertThatThrownBy(() -> claim.settle(outsider)).isInstanceOf(NotAllowedException.class);
            assertThat(claim.getStatus()).isEqualTo(ClaimStatus.APPROVED);
        }
    }

    @Test
    void cannotSettleBeforeApproval() {
        assertThatThrownBy(() -> pickedUp().settle(other)).isInstanceOf(ConflictException.class);
    }

    private Claim approvedBy(Actor approver) {
        Claim claim = pickedUp();
        claim.approve(approver, money("4000"));
        return claim;
    }

    private Claim pickedUp() {
        Claim claim = claim();
        claim.pickUp(officer);
        return claim;
    }

    private Claim claim() {
        return Claim.submit("alice", ClaimType.MOTOR, Market.SG, "POL-1", LocalDate.now(), "Bump", money("5000"));
    }

    private static BigDecimal money(String amount) { return new BigDecimal(amount); }
}
