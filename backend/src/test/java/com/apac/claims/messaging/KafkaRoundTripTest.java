package com.apac.claims.messaging;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.apac.claims.claim.ClaimRequests.Submit;
import com.apac.claims.claim.ClaimService;
import com.apac.claims.claim.ClaimType;
import com.apac.claims.claim.Market;
import com.apac.claims.notification.NotificationRepository;
import com.apac.claims.security.Actor;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;

/** Runs the real Kafka path against a broker started inside the test. */
@SpringBootTest(properties = {
        "app.seed-demo-data=false", "app.outbox.poll-ms=100", "spring.datasource.url=jdbc:h2:mem:kafka-test;DB_CLOSE_DELAY=-1",
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}"})
@EmbeddedKafka(partitions = 3, topics = {KafkaMessaging.TOPIC, KafkaMessaging.DEAD_LETTER_TOPIC})
@ActiveProfiles("kafka")
class KafkaRoundTripTest {

    @Autowired ClaimService service;
    @Autowired NotificationRepository notifications;
    @Autowired OutboxRepository outbox;
    @Autowired KafkaTemplate<Object, Object> kafka;

    @Test
    void eventTravelsThroughKafkaAndADuplicateIsIgnored() {
        service.submit(new Actor("alice", Actor.Role.CLAIMANT, null), new Submit(ClaimType.MOTOR, Market.SG,
                "POL-1", LocalDate.now(), "Bump", new BigDecimal("500")));
        await().atMost(30, SECONDS).until(() -> notifications.count() == 1);

        // Send the same event again, as Kafka may
        OutboxEvent sent = outbox.findAll().getFirst();
        kafka.send(KafkaMessaging.TOPIC, sent.getClaimId().toString(), sent.getPayload()).join();
        await().during(2, SECONDS).atMost(10, SECONDS).until(() -> notifications.count() == 1);
        assertThat(notifications.findTop20ByRecipientOrderByIdDesc("alice")).hasSize(1);
    }
}
