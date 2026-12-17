package com.apac.claims.claim;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClaimActivityRepository extends JpaRepository<ClaimActivity, Long> {
    List<ClaimActivity> findByClaimIdOrderById(UUID claimId);
}
