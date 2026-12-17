package com.apac.claims.notification;

import com.apac.claims.messaging.ClaimEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Turns claim events into notifications. Depends on the event only, never on the claim tables. */
@Component
public class NotificationHandler {

    private final NotificationRepository repository;
    private final ObjectMapper json;

    public NotificationHandler(NotificationRepository repository, ObjectMapper json) {
        this.repository = repository;
        this.json = json;
    }

    @Transactional
    public void handle(String payload) {
        ClaimEvent e = parse(payload);
        // Duplicate delivery is normal. The unique constraint on event_id backs this check up.
        if (repository.existsByEventId(e.eventId())) return;

        boolean forOfficer = e.type() == ClaimEvent.Type.INFORMATION_PROVIDED;
        String text = switch (e.type()) {
            case CLAIM_SUBMITTED -> "We received your claim %s.";
            case CLAIM_PICKED_UP -> "A claims officer is now reviewing claim %s.";
            case INFORMATION_REQUESTED -> "We need more information for claim %s.";
            case INFORMATION_PROVIDED -> "The claimant answered your question on claim %s.";
            case CLAIM_APPROVED -> "Good news: claim %s was approved.";
            case CLAIM_REJECTED -> "A decision was made on claim %s. Please open it for details.";
            case CLAIM_SETTLED -> "Claim %s has been settled.";
        };
        repository.save(new Notification(e.eventId(), forOfficer ? e.assignedOfficer() : e.claimant(),
                e.claimId(), text.formatted(e.reference())));
    }

    private ClaimEvent parse(String payload) {
        try {
            return json.readValue(payload, ClaimEvent.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Unreadable claim event", ex);
        }
    }
}
