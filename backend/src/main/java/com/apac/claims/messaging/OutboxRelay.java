package com.apac.claims.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Sends stored events in order. If we crash after publishing but before marking the row,
 * the event is sent again: delivery is at-least-once, so consumers must ignore duplicates.
 */
@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxRepository repository;
    private final EventPublisher publisher;

    public OutboxRelay(OutboxRepository repository, EventPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-ms}")
    public void publishPending() {
        for (OutboxEvent event : repository.findTop50ByPublishedAtIsNullOrderById()) {
            try {
                publisher.publish(event.getClaimId().toString(), event.getPayload());
            } catch (RuntimeException e) {
                // Stop here so later events cannot overtake this one. The next run retries.
                log.warn("Outbox event {} not published, will retry: {}", event.getId(), e.getMessage());
                return;
            }
            event.markPublished();
            repository.save(event);
        }
    }
}
