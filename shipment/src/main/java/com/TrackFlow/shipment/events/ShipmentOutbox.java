package com.TrackFlow.shipment.events;

import com.TrackFlow.shipment.entities.CashAmount;
import com.TrackFlow.shipment.entities.OutboxEvent;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.ShipmentStatusHistory;
import com.TrackFlow.shipment.entities.StatusChange;
import com.TrackFlow.shipment.repositories.OutboxEventRepository;
import com.TrackFlow.shipment.security.Employee;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.UUID;

/** Saves the events in the transaction of the caller. OutboxRelay sends them to Kafka later. */
@Slf4j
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
                change.placeType(), change.place(), change.cityCode(), change.changedByName(), change.changedAt()));
    }

    public void addStatusChanged(ShipmentStatusHistory line) {
        Shipment shipment = line.getShipment();
        StatusChange change = line.getChange();
        save(shipment, "SHIPMENT_STATUS_CHANGED", new ShipmentStatusChangedEvent(
                UUID.randomUUID(), shipment.getTrackingNumber(), shipment.getCustomerId(),
                line.getFromStatus(), line.getToStatus(),
                change.placeType(), change.place(), change.cityCode(), change.changedByName(), change.changedAt(),
                change.failureReason()));
        log.info("Shipment {} status changed: {} -> {}",
                shipment.getTrackingNumber(), line.getFromStatus(), line.getToStatus());
    }

    /** The cash is always of the origin agency. An amount of 0 moves no cash, so it has no event. */
    public void addCash(Shipment shipment, CashAmount cash, Employee employee, Instant paidAt) {
        if (cash.amount().signum() == 0) {
            return;
        }
        save(shipment, "SHIPMENT_CASH", new ShipmentCashEvent(
                UUID.randomUUID(), shipment.getTrackingNumber(), cash.type(), cash.amount(),
                shipment.getOrigin().agencyId(), employee.id(), employee.name(), paidAt));
        log.info("Shipment {} cash: {} {} MAD", shipment.getTrackingNumber(), cash.type(), cash.amount());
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
