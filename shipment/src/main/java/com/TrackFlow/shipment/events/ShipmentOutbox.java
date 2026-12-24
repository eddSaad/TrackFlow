package com.TrackFlow.shipment.events;

import com.TrackFlow.shipment.entities.OutboxEvent;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.ShipmentStatusHistory;
import com.TrackFlow.shipment.entities.StatusChange;
import com.TrackFlow.shipment.repositories.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

/** Saves the events in the transaction of the caller. OutboxRelay sends them to Kafka later. */
@Component
@RequiredArgsConstructor
public class ShipmentOutbox {

    private final OutboxEventRepository outboxEventRepository;
    private final JsonMapper jsonMapper;

    public void addCreated(ShipmentStatusHistory line) {
        Shipment shipment = line.getShipment();
        StatusChange change = line.getChange();
        save(shipment, "SHIPMENT_CREATED", new ShipmentCreatedEvent(
                UUID.randomUUID(), shipment.getTrackingNumber(), shipment.getCustomerId(), line.getToStatus(),
                change.place(), change.cityCode(), change.changedByName(), change.changedAt()));
    }

    public void addStatusChanged(ShipmentStatusHistory line) {
        Shipment shipment = line.getShipment();
        StatusChange change = line.getChange();
        save(shipment, "SHIPMENT_STATUS_CHANGED", new ShipmentStatusChangedEvent(
                UUID.randomUUID(), shipment.getTrackingNumber(), shipment.getCustomerId(),
                line.getFromStatus(), line.getToStatus(),
                change.place(), change.cityCode(), change.changedByName(), change.changedAt()));
    }

    private void save(Shipment shipment, String eventType, Object event) {
        OutboxEvent outbox = new OutboxEvent();
        outbox.setAggregateType("Shipment");
        outbox.setAggregateId(shipment.getTrackingNumber());
        outbox.setEventType(eventType);
        outbox.setPayload(jsonMapper.writeValueAsString(event));
        outboxEventRepository.save(outbox);
    }
}
