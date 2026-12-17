package com.apac.claims.workload;

import com.apac.claims.claim.Claim;
import com.apac.claims.claim.ClaimStatus;
import com.apac.claims.claim.Market;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** Read-only reporting queries. The database does the adding up, not Java. */
public interface WorkloadRepository extends Repository<Claim, UUID> {

    record StatusCount(ClaimStatus status, long count) { }
    record MarketExposure(Market market, long openClaims, BigDecimal exposure) { }
    record OfficerOpen(String officer, long openClaims) { }
    record Decision(String officer, Instant createdAt, Instant decidedAt) { }

    @Query("""
            select new com.apac.claims.workload.WorkloadRepository$StatusCount(c.status, count(c))
            from Claim c where c.market in :markets group by c.status""")
    List<StatusCount> countByStatus(@Param("markets") Collection<Market> markets);

    /** Same rule as Claim.exposure(): approved amount, else reserve, else the claimant's estimate. */
    @Query("""
            select new com.apac.claims.workload.WorkloadRepository$MarketExposure(
                c.market, count(c), sum(coalesce(c.approvedAmount, c.reserveAmount, c.estimatedAmount)))
            from Claim c where c.market in :markets and c.status in :open
            group by c.market order by c.market""")
    List<MarketExposure> exposure(@Param("markets") Collection<Market> markets,
                                  @Param("open") Collection<ClaimStatus> open);

    @Query("""
            select new com.apac.claims.workload.WorkloadRepository$OfficerOpen(c.assignedOfficer, count(c))
            from Claim c where c.market in :markets and c.status in :open and c.assignedOfficer is not null
            group by c.assignedOfficer""")
    List<OfficerOpen> openByOfficer(@Param("markets") Collection<Market> markets,
                                    @Param("open") Collection<ClaimStatus> open);

    @Query("""
            select new com.apac.claims.workload.WorkloadRepository$Decision(
                c.assignedOfficer, c.createdAt, c.decidedAt)
            from Claim c where c.market in :markets and c.decidedAt >= :since""")
    List<Decision> decisionsSince(@Param("markets") Collection<Market> markets, @Param("since") Instant since);

    @Query("""
            select count(c) from Claim c
            where c.market in :markets and c.status in :open and c.createdAt < :before""")
    long countOpenOlderThan(@Param("markets") Collection<Market> markets,
                            @Param("open") Collection<ClaimStatus> open, @Param("before") Instant before);
}
