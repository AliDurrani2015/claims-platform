package com.apac.claims.messaging;

import com.apac.claims.notification.NotificationHandler;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.stereotype.Component;
import org.springframework.util.backoff.FixedBackOff;

/** Everything that needs a broker. Active only with the "kafka" profile. */
@Configuration
@Profile("kafka")
public class KafkaMessaging {

    public static final String TOPIC = "claims.events.v1";
    public static final String DEAD_LETTER_TOPIC = TOPIC + "-dlt";

    @Bean
    NewTopic claimEvents() { return TopicBuilder.name(TOPIC).partitions(3).replicas(1).build(); }

    @Bean
    NewTopic claimEventsDeadLetter() {
        return TopicBuilder.name(DEAD_LETTER_TOPIC).partitions(3).replicas(1).build();
    }

    /** Three retries one second apart, then park the message so it cannot block the partition. */
    @Bean
    DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> kafka) {
        return new DefaultErrorHandler(new DeadLetterPublishingRecoverer(kafka), new FixedBackOff(1000, 3));
    }

    @Component
    @Profile("kafka")
    static class Publisher implements EventPublisher {
        private final KafkaTemplate<Object, Object> kafka;

        Publisher(KafkaTemplate<Object, Object> kafka) { this.kafka = kafka; }

        /** The key is the claim id: events for one claim share a partition and stay in order. */
        @Override
        public void publish(String key, String payload) {
            try {
                kafka.send(TOPIC, key, payload).get(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while publishing", e);
            } catch (Exception e) {
                throw new IllegalStateException("Kafka did not confirm the event", e);
            }
        }
    }

    @Component
    @Profile("kafka")
    static class Listener {
        private final NotificationHandler handler;

        Listener(NotificationHandler handler) { this.handler = handler; }

        @KafkaListener(topics = TOPIC)
        void onEvent(String payload) { handler.handle(payload); }
    }
}
