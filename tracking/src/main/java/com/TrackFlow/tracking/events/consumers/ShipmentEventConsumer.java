package com.TrackFlow.tracking.events.consumers;

import com.TrackFlow.tracking.entities.TrackingEvent;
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
        trackingService.record(TrackingEvent.builder()
                .eventId(event.eventId())
                .trackingNumber(event.trackingNumber())
                .customerId(event.customerId())
                .newStatus(event.newStatus())
                .placeType(event.placeType())
                .place(event.place())
                .cityCode(event.cityCode())
                .changedByName(event.changedByName())
                .occurredAt(event.occurredAt())
                .build());
    }

    @KafkaListener(
        topics = "shipment.status-changed",
        properties = "spring.json.value.default.type=com.TrackFlow.tracking.events.ShipmentStatusChangedEvent"
    )
    public void onShipmentStatusChanged(ShipmentStatusChangedEvent event) {
        trackingService.record(TrackingEvent.builder()
                .eventId(event.eventId())
                .trackingNumber(event.trackingNumber())
                .customerId(event.customerId())
                .previousStatus(event.previousStatus())
                .newStatus(event.newStatus())
                .placeType(event.placeType())
                .place(event.place())
                .cityCode(event.cityCode())
                .changedByName(event.changedByName())
                .occurredAt(event.occurredAt())
                .failureReason(event.failureReason())
                .build());
    }
}
