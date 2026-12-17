package com.apac.claims.messaging;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

@Entity
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private UUID claimId;
    private String type;
    @Column(length = 4000)
    private String payload;
    private Instant createdAt;
    private Instant publishedAt;

    protected OutboxEvent() { }

    OutboxEvent(UUID claimId, String type, String payload) {
        this.claimId = claimId;
        this.type = type;
        this.payload = payload;
        this.createdAt = Instant.now();
    }

    void markPublished() { publishedAt = Instant.now(); }

    public Long getId() { return id; }
    public UUID getClaimId() { return claimId; }
    public String getPayload() { return payload; }
}
