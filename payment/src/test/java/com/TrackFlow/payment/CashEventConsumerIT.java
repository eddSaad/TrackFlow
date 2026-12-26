package com.TrackFlow.payment;

import com.TrackFlow.payment.events.CashEventReader;
import com.TrackFlow.payment.repositories.CashMovementRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.TrackFlow.payment.CashEvents.event;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** With a real Kafka. Run it with ./mvnw test -Dtest=CashEventConsumerIT */
@SpringBootTest(properties = {"spring.kafka.listener.auto-startup=true", "spring.kafka.admin.auto-create=true"})
@ActiveProfiles("test")
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class CashEventConsumerIT {

    private static final String TOPIC = "shipment.cash";

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("apache/kafka:3.8.0"));

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @MockitoSpyBean
    private CashEventReader reader;
    @MockitoSpyBean
    private CashMovementRepository repository;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void eachType_isSaved_andADuplicateIsSavedOnce() {
        UUID paid = UUID.randomUUID();
        String paidEvent = event(paid, "TF-IT-1", "SHIPMENT_PAID", "76.00");

        kafkaTemplate.send(TOPIC, "TF-IT-1", paidEvent);
        kafkaTemplate.send(TOPIC, "TF-IT-1", paidEvent);
        kafkaTemplate.send(TOPIC, "TF-IT-1", event(UUID.randomUUID(), "TF-IT-1", "REFUND", "56.00"));
        kafkaTemplate.send(TOPIC, "TF-IT-1", event(UUID.randomUUID(), "TF-IT-1", "RETURN_FEE", "35.00"));

        // The events of a shipment arrive in order: when the last one is saved, the duplicate was already read
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> assertThat(movements("TF-IT-1"))
                .containsExactlyInAnyOrder("SHIPMENT_PAID 76.00", "REFUND 56.00", "RETURN_FEE 35.00"));
        assertThat(deadLetters("TF-IT-1", Duration.ofSeconds(2))).isEmpty();
    }

    @Test
    void invalidEvent_goesUnchangedToTheDeadLetterTopic_withoutNewTries(CapturedOutput output) {
        String invalid = event(UUID.randomUUID(), "TF-IT-2", "TIP", "76.00");

        kafkaTemplate.send(TOPIC, "TF-IT-2", invalid);
        kafkaTemplate.send(TOPIC, "TF-IT-3", event(UUID.randomUUID(), "TF-IT-3", "REFUND", "10.00"));

        assertThat(deadLetters("TF-IT-2", Duration.ofSeconds(20))).containsExactly(invalid);
        verify(reader, times(1)).read(invalid);
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(movements("TF-IT-3")).containsExactly("REFUND 10.00"));
        assertThat(movements("TF-IT-2")).isEmpty();
        assertThat(output).contains("Cash event sent to the dead-letter topic: TF-IT-2").doesNotContain("Sara Agent");
    }

    @Test
    void databaseUnavailable_makesTheEventWait_andNeverGoToTheDeadLetterTopic(CapturedOutput output) {
        UUID eventId = UUID.randomUUID();
        doThrow(databaseDown(), databaseDown(), databaseDown(), databaseDown(), databaseDown()).doReturn(false)
                .when(repository).existsById(eventId);

        kafkaTemplate.send(TOPIC, "TF-IT-4", event(eventId, "TF-IT-4", "SHIPMENT_PAID", "76.00"));

        // 5 failures: one more than what the other errors can have
        await().atMost(Duration.ofSeconds(40)).untilAsserted(() ->
                assertThat(movements("TF-IT-4")).containsExactly("SHIPMENT_PAID 76.00"));
        verify(repository, times(6)).existsById(eventId);
        assertThat(deadLetters("TF-IT-4", Duration.ofSeconds(2))).isEmpty();
        assertThat(output).contains("Database unavailable, cash event waits: TF-IT-4").doesNotContain("Sara Agent");
    }

    @Test
    void otherError_isTriedAgainThreeTimes_thenGoesToTheDeadLetterTopic(CapturedOutput output) {
        UUID eventId = UUID.randomUUID();
        String event = event(eventId, "TF-IT-5", "SHIPMENT_PAID", "76.00");
        doThrow(new DataIntegrityViolationException("refused")).when(repository).existsById(eventId);

        kafkaTemplate.send(TOPIC, "TF-IT-5", event);

        assertThat(deadLetters("TF-IT-5", Duration.ofSeconds(20))).containsExactly(event);
        verify(repository, times(4)).existsById(eventId);
        assertThat(movements("TF-IT-5")).isEmpty();
        assertThat(output).doesNotContain("Sara Agent");
    }

    private static Exception databaseDown() {
        return new DataAccessResourceFailureException("database down");
    }

    private List<String> movements(String trackingNumber) {
        return jdbcTemplate.queryForList(
                "SELECT type || ' ' || amount FROM cash_movement WHERE tracking_number = ?", String.class, trackingNumber);
    }

    /** Waits until this shipment has an event in the dead-letter topic, or until the end of the time. */
    private List<String> deadLetters(String trackingNumber, Duration maxWait) {
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(Map.of(
                "bootstrap.servers", kafka.getBootstrapServers(),
                "group.id", "dlt-test-" + UUID.randomUUID(),
                "auto.offset.reset", "earliest"), new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of(TOPIC + ".DLT"));
            long end = System.nanoTime() + maxWait.toNanos();
            List<String> found = List.of();
            while (found.isEmpty() && System.nanoTime() < end) {
                List<ConsumerRecord<String, String>> records = new ArrayList<>();
                consumer.poll(Duration.ofMillis(500)).forEach(records::add);
                found = records.stream().filter(record -> trackingNumber.equals(record.key()))
                        .map(ConsumerRecord::value).toList();
            }
            return found;
        }
    }
}
