package com.apac.claims.claim;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClaimRepository extends JpaRepository<Claim, UUID> {

    List<Claim> findByClaimantOrderByCreatedAtDesc(String claimant);

    Page<Claim> findByMarketInAndStatusIn(
            Collection<Market> markets, Collection<ClaimStatus> statuses, Pageable page);

    Page<Claim> findByMarketInAndStatusInAndAssignedOfficer(
            Collection<Market> markets, Collection<ClaimStatus> statuses, String officer, Pageable page);
}
