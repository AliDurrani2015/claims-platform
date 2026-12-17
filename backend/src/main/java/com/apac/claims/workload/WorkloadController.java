package com.apac.claims.workload;

import com.apac.claims.claim.ClaimStatus;
import com.apac.claims.claim.Market;
import com.apac.claims.security.Actor;
import com.apac.claims.workload.WorkloadRepository.Decision;
import com.apac.claims.workload.WorkloadRepository.OfficerOpen;
import com.apac.claims.workload.WorkloadRepository.StatusCount;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Officers see their own market; managers see all of them. */
@RestController
@RequestMapping("/api/staff/workload")
public class WorkloadController {

    private static final int OVERDUE_DAYS = 7;
    private static final int PERFORMANCE_DAYS = 30;

    public record Exposure(Market market, String currency, long openClaims, BigDecimal amount) { }
    public record Officer(String officer, long openClaims, long decidedLast30Days) { }

    /** Exposure is listed per currency and never added together across currencies. */
    public record Workload(Map<ClaimStatus, Long> claimsByStatus, long overdueClaims,
                           Double averageHoursToDecision, List<Exposure> exposure, List<Officer> officers) { }

    private final WorkloadRepository repository;

    public WorkloadController(WorkloadRepository repository) { this.repository = repository; }

    @GetMapping
    public Workload workload(@AuthenticationPrincipal Jwt jwt) {
        List<Market> markets = Actor.from(jwt).markets();
        List<ClaimStatus> open = ClaimStatus.open();
        Instant now = Instant.now();

        Map<ClaimStatus, Long> byStatus = new LinkedHashMap<>();
        for (ClaimStatus s : ClaimStatus.values()) byStatus.put(s, 0L);
        for (StatusCount c : repository.countByStatus(markets)) byStatus.put(c.status(), c.count());

        List<Decision> decisions = repository.decisionsSince(markets, now.minus(Duration.ofDays(PERFORMANCE_DAYS)));
        // null, not zero, when nothing was decided: "0 hours" would look like perfect performance
        Double averageHours = decisions.isEmpty() ? null : decisions.stream()
                .mapToLong(d -> Duration.between(d.createdAt(), d.decidedAt()).toMinutes())
                .average().orElseThrow() / 60;

        List<Exposure> exposure = repository.exposure(markets, open).stream()
                .map(e -> new Exposure(e.market(), e.market().currency(), e.openClaims(), e.exposure())).toList();

        return new Workload(byStatus,
                repository.countOpenOlderThan(markets, open, now.minus(Duration.ofDays(OVERDUE_DAYS))),
                averageHours, exposure, officers(repository.openByOfficer(markets, open), decisions));
    }

    private List<Officer> officers(List<OfficerOpen> open, List<Decision> decisions) {
        Map<String, Long> openCount = open.stream()
                .collect(Collectors.toMap(OfficerOpen::officer, OfficerOpen::openClaims));
        Map<String, Long> decidedCount = decisions.stream()
                .collect(Collectors.groupingBy(Decision::officer, Collectors.counting()));
        TreeSet<String> names = new TreeSet<>(openCount.keySet());
        names.addAll(decidedCount.keySet());
        return names.stream().map(n -> new Officer(n, openCount.getOrDefault(n, 0L),
                decidedCount.getOrDefault(n, 0L))).toList();
    }
}
