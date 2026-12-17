package com.apac.claims.claim;

import com.apac.claims.security.Actor;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/claims")
public class ClaimantClaimController {

    private final ClaimService service;

    public ClaimantClaimController(ClaimService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClaimViews.ForClaimant submit(@AuthenticationPrincipal Jwt jwt,
                                         @Valid @RequestBody ClaimRequests.Submit request) {
        return service.submit(Actor.from(jwt), request);
    }

    @GetMapping
    public List<ClaimViews.ForClaimant> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.myClaims(Actor.from(jwt));
    }

    @GetMapping("/{id}")
    public ClaimViews.ForClaimant one(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") UUID id) {
        return service.myClaim(Actor.from(jwt), id);
    }

    @PostMapping("/{id}/information")
    public ClaimViews.ForClaimant answer(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") UUID id,
                                         @Valid @RequestBody ClaimRequests.Answer request) {
        return service.provideInformation(Actor.from(jwt), id, request.answer());
    }
}
