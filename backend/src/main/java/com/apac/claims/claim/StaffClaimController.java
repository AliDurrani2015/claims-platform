package com.apac.claims.claim;

import com.apac.claims.security.Actor;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints are business actions, not a generic "set status", so each can have its own rules. */
@RestController
@RequestMapping("/api/staff/claims")
public class StaffClaimController {

    private final ClaimService service;

    public StaffClaimController(ClaimService service) { this.service = service; }

    @GetMapping
    public ClaimViews.StaffPage search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(name = "filter", defaultValue = "OPEN") ClaimService.StaffFilter filter,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        return service.search(Actor.from(jwt), filter, page, size);
    }

    @GetMapping("/{id}")
    public ClaimViews.ForStaff one(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") UUID id) {
        return service.staffClaim(Actor.from(jwt), id);
    }

    @PostMapping("/{id}/pick-up")
    public ClaimViews.ForStaff pickUp(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") UUID id) {
        return service.pickUp(Actor.from(jwt), id);
    }

    @PostMapping("/{id}/request-information")
    public ClaimViews.ForStaff requestInformation(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") UUID id,
                                                  @Valid @RequestBody ClaimRequests.Question request) {
        return service.requestInformation(Actor.from(jwt), id, request.question());
    }

    @PostMapping("/{id}/reserve")
    public ClaimViews.ForStaff reserve(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") UUID id,
                                       @Valid @RequestBody ClaimRequests.Amount request) {
        return service.setReserve(Actor.from(jwt), id, request);
    }

    @PostMapping("/{id}/approve")
    public ClaimViews.ForStaff approve(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") UUID id,
                                       @Valid @RequestBody ClaimRequests.Amount request) {
        return service.approve(Actor.from(jwt), id, request);
    }

    @PostMapping("/{id}/reject")
    public ClaimViews.ForStaff reject(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") UUID id,
                                      @Valid @RequestBody ClaimRequests.Reason request) {
        return service.reject(Actor.from(jwt), id, request.reason());
    }

    @PostMapping("/{id}/settle")
    public ClaimViews.ForStaff settle(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") UUID id) {
        return service.settle(Actor.from(jwt), id);
    }
}
