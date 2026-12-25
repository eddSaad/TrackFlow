package com.TrackFlow.tracking;

import com.TrackFlow.tracking.entities.TrackingEvent;
import com.TrackFlow.tracking.entities.enums.FailureReason;
import com.TrackFlow.tracking.entities.enums.PlaceType;
import com.TrackFlow.tracking.entities.enums.ShipmentStatus;
import com.TrackFlow.tracking.events.ShipmentCreatedEvent;
import com.TrackFlow.tracking.events.ShipmentStatusChangedEvent;
import com.TrackFlow.tracking.repository.TrackingEventRepository;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

@SpringBootTest
@Testcontainers
class ShipmentEventConsumerIT {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("apache/kafka:3.8.0"));

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @MockitoSpyBean
    private TrackingEventRepository repository;

    @BeforeEach
    void clean() {
        reset(repository);
        repository.deleteAll();
    }

    private ShipmentCreatedEvent created(UUID eventId, String trackingNumber, UUID customerId) {
        return new ShipmentCreatedEvent(eventId, trackingNumber, customerId,
                ShipmentStatus.RECEIVED_AT_AGENCY, PlaceType.AGENCY, "Agence Guéliz", "MAR", "Sara Agent", Instant.now());
    }

    private ShipmentStatusChangedEvent changed(UUID eventId, String trackingNumber, UUID customerId) {
        return new ShipmentStatusChangedEvent(eventId, trackingNumber, customerId,
                ShipmentStatus.RECEIVED_AT_AGENCY, ShipmentStatus.CANCELED,
                PlaceType.AGENCY, "Agence Guéliz", "MAR", "Sara Agent", Instant.now(), null);
    }

    @Test
    void createdEvent_isStoredWithoutPreviousStatus() {
        UUID eventId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        kafkaTemplate.send("shipment.created", "TF-IT-1", created(eventId, "TF-IT-1", customerId));

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            // An assertion, because await() tries again only after a failed assertion
            assertThat(repository.findById(eventId)).isPresent();
            TrackingEvent saved = repository.findById(eventId).orElseThrow();
            assertThat(saved.getTrackingNumber()).isEqualTo("TF-IT-1");
            assertThat(saved.getCustomerId()).isEqualTo(customerId);
            assertThat(saved.getPreviousStatus()).isNull();
            assertThat(saved.getNewStatus()).isEqualTo(ShipmentStatus.RECEIVED_AT_AGENCY);
            assertThat(saved.getPlaceType()).isEqualTo(PlaceType.AGENCY);
            assertThat(saved.getPlace()).isEqualTo("Agence Guéliz");
            assertThat(saved.getCityCode()).isEqualTo("MAR");
            assertThat(saved.getChangedByName()).isEqualTo("Sara Agent");
        });
    }

    @Test
    void statusChangedEvent_isStoredWithBothStatuses() {
        UUID eventId = UUID.randomUUID();

        kafkaTemplate.send("shipment.status-changed", "TF-IT-2", changed(eventId, "TF-IT-2", UUID.randomUUID()));

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            assertThat(repository.findById(eventId)).isPresent();
            TrackingEvent saved = repository.findById(eventId).orElseThrow();
            assertThat(saved.getPreviousStatus()).isEqualTo(ShipmentStatus.RECEIVED_AT_AGENCY);
            assertThat(saved.getNewStatus()).isEqualTo(ShipmentStatus.CANCELED);
            assertThat(saved.getChangedByName()).isEqualTo("Sara Agent");
            assertThat(saved.getFailureReason()).isNull();
        });
    }

    @Test
    void failedHomeDelivery_isStoredWithItsReason() {
        UUID eventId = UUID.randomUUID();
        // The JSON of the shipment service, not the class of this service
        String json = """
                {"eventId":"%s","trackingNumber":"TF-IT-6","customerId":"%s",
                 "previousStatus":"OUT_FOR_DELIVERY","newStatus":"DELIVERY_FAILED","placeType":"HOME","place":null,
                 "cityCode":"CAS","changedByName":"Mounir Motorbike","occurredAt":"2026-12-23T14:00:00Z",
                 "failureReason":"WRONG_ADDRESS"}""".formatted(eventId, UUID.randomUUID());

        kafkaTemplate.send(new ProducerRecord<>("shipment.status-changed", "TF-IT-6", new ObjectMapper().readTree(json)));

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            assertThat(repository.findById(eventId)).isPresent();
            TrackingEvent saved = repository.findById(eventId).orElseThrow();
            assertThat(saved.getPlaceType()).isEqualTo(PlaceType.HOME);
            assertThat(saved.getPlace()).isNull();
            assertThat(saved.getFailureReason()).isEqualTo(FailureReason.WRONG_ADDRESS);
        });
    }

    @Test
    void eventsOfSameShipment_areReturnedInOrder() {
        UUID customerId = UUID.randomUUID();
        kafkaTemplate.send("shipment.created", "TF-IT-3", created(UUID.randomUUID(), "TF-IT-3", customerId));
        kafkaTemplate.send("shipment.status-changed", "TF-IT-3", changed(UUID.randomUUID(), "TF-IT-3", customerId));

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            List<TrackingEvent> events = repository.findByTrackingNumberOrderByOccurredAtAsc("TF-IT-3");
            assertThat(events).hasSize(2);
            assertThat(events.get(0).getOccurredAt()).isBeforeOrEqualTo(events.get(1).getOccurredAt());
        });
    }

    @Test
    void duplicateEvent_isStoredOnce_andNotSentToDlt() {
        UUID eventId = UUID.randomUUID();
        ShipmentCreatedEvent event = created(eventId, "TF-IT-4", UUID.randomUUID());

        kafkaTemplate.send("shipment.created", "TF-IT-4", event);
        kafkaTemplate.send("shipment.created", "TF-IT-4", event);

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                assertThat(repository.findByTrackingNumberOrderByOccurredAtAsc("TF-IT-4")).hasSize(1));

        // laisser le temps au deuxième message d'être traité
        try (KafkaConsumer<String, String> dltConsumer = dltConsumer("shipment.created.DLT")) {
            ConsumerRecords<String, String> records = dltConsumer.poll(Duration.ofSeconds(5));
            assertThat(records.count()).isZero();
        }
        assertThat(repository.findByTrackingNumberOrderByOccurredAtAsc("TF-IT-4")).hasSize(1);
    }

    @Test
    void mongoFailure_sendsEventToDlt() {
        UUID eventId = UUID.randomUUID();
        doThrow(new DataAccessResourceFailureException("mongo down"))
                .when(repository).insert(any(TrackingEvent.class));

        kafkaTemplate.send("shipment.created", "TF-IT-5", created(eventId, "TF-IT-5", UUID.randomUUID()));

        try (KafkaConsumer<String, String> dltConsumer = dltConsumer("shipment.created.DLT")) {
            await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
                ConsumerRecords<String, String> records = dltConsumer.poll(Duration.ofMillis(500));
                assertThat(records.count()).isPositive();
                assertThat(records.iterator().next().value()).contains("TF-IT-5");
            });
        }
        reset(repository);
        assertThat(repository.findByTrackingNumberOrderByOccurredAtAsc("TF-IT-5")).isEmpty();
    }

    private KafkaConsumer<String, String> dltConsumer(String topic) {
        Properties props = new Properties();
        props.put("bootstrap.servers", kafka.getBootstrapServers());
        props.put("group.id", "dlt-test-" + UUID.randomUUID());
        props.put("auto.offset.reset", "earliest");
        props.put("key.deserializer", StringDeserializer.class.getName());
        props.put("value.deserializer", StringDeserializer.class.getName());
        KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props);
        consumer.subscribe(List.of(topic));
        return consumer;
    }
}