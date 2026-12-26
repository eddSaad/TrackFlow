package com.TrackFlow.shipment;

import com.TrackFlow.shipment.entities.OutboxEvent;
import com.TrackFlow.shipment.events.OutboxRelay;
import com.TrackFlow.shipment.repositories.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxRelayTest {

    @Mock
    private OutboxEventRepository repository;
    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;
    @InjectMocks
    private OutboxRelay relay;

    @ParameterizedTest
    @CsvSource({"SHIPMENT_CREATED,shipment.created", "SHIPMENT_STATUS_CHANGED,shipment.status-changed",
            "SHIPMENT_CASH,shipment.cash"})
    void event_isSentToItsTopic_withTheTrackingNumberAsKey(String eventType, String topic) {
        OutboxEvent event = waitingEvent(eventType);
        when(kafkaTemplate.send(topic, "TF-1", "{}")).thenReturn(CompletableFuture.completedFuture(null));

        relay.publish();

        verify(kafkaTemplate).send(topic, "TF-1", "{}");
        assertThat(event.isPublished()).isTrue();
    }

    @Test
    void eventRefusedByKafka_staysInTheOutbox() {
        OutboxEvent event = waitingEvent("SHIPMENT_CREATED");
        when(kafkaTemplate.send("shipment.created", "TF-1", "{}"))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("Kafka is down")));

        relay.publish();

        assertThat(event.isPublished()).isFalse();
    }

    private OutboxEvent waitingEvent(String eventType) {
        OutboxEvent event = new OutboxEvent();
        event.setEventType(eventType);
        event.setAggregateId("TF-1");
        event.setPayload("{}");
        when(repository.findTop100ByPublishedFalseOrderByCreatedAtAsc()).thenReturn(List.of(event));
        return event;
    }
}
