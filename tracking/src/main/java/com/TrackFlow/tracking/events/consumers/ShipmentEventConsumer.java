package com.TrackFlow.tracking.events.consumers;

import com.TrackFlow.tracking.events.ShipmentCreatedEvent;
import com.TrackFlow.tracking.events.ShipmentStatusChangedEvent;
import com.TrackFlow.tracking.services.TrackingService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ShipmentEventConsumer {

    private final TrackingService trackingService;

    @KafkaListener(
        topics = "shipment.created",
        properties = "spring.json.value.default.type=com.TrackFlow.tracking.events.ShipmentCreatedEvent"
    )
    public void onShipmentCreated(ShipmentCreatedEvent event) {
        trackingService.record(event.eventId(), event.trackingNumber(), event.customerId(),
                null, event.status(), event.occurredAt());
    }

    @KafkaListener(
        topics = "shipment.status-changed",
        properties = "spring.json.value.default.type=com.TrackFlow.tracking.events.ShipmentStatusChangedEvent"
    )
    public void onShipmentStatusChanged(ShipmentStatusChangedEvent event) {
        trackingService.record(event.eventId(), event.trackingNumber(), event.customerId(),
                event.previousStatus(), event.newStatus(), event.occurredAt());
    }
}