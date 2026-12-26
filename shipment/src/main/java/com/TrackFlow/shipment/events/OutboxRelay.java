package com.TrackFlow.shipment.events;

import com.TrackFlow.shipment.entities.OutboxEvent;
import com.TrackFlow.shipment.repositories.OutboxEventRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxRelay {

    private final OutboxEventRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedDelay = 2000)
    @Transactional
    public void publish() {

        for (OutboxEvent e :
                repository.findTop100ByPublishedFalseOrderByCreatedAtAsc()) {

            try {
                String topic = topicFor(e.getEventType());

                kafkaTemplate.send(
                        topic,
                        e.getAggregateId(),
                        e.getPayload()
                ).join();

                e.setPublished(true);

                log.info(
                        "Outbox event published: {} -> {}",
                        e.getEventType(),
                        topic
                );

            } catch (Exception ex) {

                log.error(
                        "Failed to publish outbox event: {}",
                        e.getId(),
                        ex
                );
            }
        }
    }

    private String topicFor(String eventType) {
        return switch (eventType) {
            case "SHIPMENT_CREATED" -> "shipment.created";
            case "SHIPMENT_STATUS_CHANGED" -> "shipment.status-changed";
            case "SHIPMENT_CASH" -> "shipment.cash";

            default -> throw new IllegalArgumentException(
                    "Unknown event type: " + eventType
            );
        };
    }
}