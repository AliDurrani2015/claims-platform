package com.apac.claims.messaging;

import com.apac.claims.claim.Claim;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stores events in the same transaction as the claim change. Sending straight to Kafka
 * from the service could lose an event (or announce a change that was rolled back).
 */
@Component
public class Outbox {

    private final OutboxRepository repository;
    private final ObjectMapper json;

    public Outbox(OutboxRepository repository, ObjectMapper json) {
        this.repository = repository;
        this.json = json;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void add(ClaimEvent.Type type, Claim claim) {
        ClaimEvent event = new ClaimEvent(UUID.randomUUID(), type, claim.getId(), claim.getReference(),
                claim.getClaimant(), claim.getAssignedOfficer(), claim.getStatus(), Instant.now());
        try {
            repository.save(new OutboxEvent(claim.getId(), type.name(), json.writeValueAsString(event)));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialise claim event", e);
        }
    }
}
