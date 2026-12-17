package com.apac.claims.messaging;

import com.apac.claims.notification.NotificationHandler;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Default: hands events to the consumer directly, so the app runs without a Kafka broker. */
@Component
@Profile("!kafka")
public class InProcessPublisher implements EventPublisher {

    private final NotificationHandler handler;

    public InProcessPublisher(NotificationHandler handler) { this.handler = handler; }

    @Override
    public void publish(String key, String payload) { handler.handle(payload); }
}
