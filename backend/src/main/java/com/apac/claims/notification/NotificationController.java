package com.apac.claims.notification;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    public record View(Long id, UUID claimId, String message, Instant createdAt) { }

    private final NotificationRepository repository;

    public NotificationController(NotificationRepository repository) { this.repository = repository; }

    @GetMapping
    public List<View> mine(@AuthenticationPrincipal Jwt jwt) {
        return repository.findTop20ByRecipientOrderByIdDesc(jwt.getSubject()).stream()
                .map(n -> new View(n.getId(), n.getClaimId(), n.getMessage(), n.getCreatedAt())).toList();
    }
}
