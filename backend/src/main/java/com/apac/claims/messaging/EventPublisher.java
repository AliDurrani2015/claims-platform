package com.apac.claims.messaging;

/** Port for sending events. Must return only once delivery is confirmed, or throw. */
public interface EventPublisher {
    void publish(String key, String payload);
}
