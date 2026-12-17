package com.apac.claims.notification;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

@Entity
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private UUID eventId;
    private String recipient;
    private UUID claimId;
    private String message;
    private Instant createdAt;

    protected Notification() { }

    Notification(UUID eventId, String recipient, UUID claimId, String message) {
        this.eventId = eventId;
        this.recipient = recipient;
        this.claimId = claimId;
        this.message = message;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public UUID getClaimId() { return claimId; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }
}
