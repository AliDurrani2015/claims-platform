package com.apac.claims.claim;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** The claim lifecycle. Every allowed move is listed here and nowhere else. */
public enum ClaimStatus {
    SUBMITTED, UNDER_REVIEW, INFORMATION_REQUESTED, APPROVED, REJECTED, SETTLED;

    private Set<ClaimStatus> next() {
        return switch (this) {
            case SUBMITTED -> Set.of(UNDER_REVIEW);
            case UNDER_REVIEW -> Set.of(INFORMATION_REQUESTED, APPROVED, REJECTED);
            case INFORMATION_REQUESTED -> Set.of(UNDER_REVIEW);
            case APPROVED -> Set.of(SETTLED);
            case REJECTED, SETTLED -> Set.of();
        };
    }

    public boolean canMoveTo(ClaimStatus target) { return next().contains(target); }

    /** Open means we may still have to pay, so it counts towards exposure. */
    public boolean isOpen() { return !next().isEmpty(); }

    public static List<ClaimStatus> open() {
        return Arrays.stream(values()).filter(ClaimStatus::isOpen).toList();
    }

    public static List<ClaimStatus> closed() {
        return Arrays.stream(values()).filter(s -> !s.isOpen()).toList();
    }
}
