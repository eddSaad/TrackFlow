package com.TrackFlow.shipment.services.implementations;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.entities.DeliveryTry;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.ShipmentStatusHistory;
import com.TrackFlow.shipment.events.ShipmentOutbox;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentNotFoundException;
import com.TrackFlow.shipment.repositories.DeliveryTryRepository;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import com.TrackFlow.shipment.security.Agent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.function.Function;

/** Saves a shipment, its history and its event in one short transaction. No other service is called here. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ShipmentWriter {

    private final ShipmentRepository shipmentRepository;
    private final DeliveryTryRepository deliveryTryRepository;
    private final ShipmentOutbox shipmentOutbox;
    private final DeliveryClock clock;

    @Transactional
    public Shipment create(Shipment shipment, Agent agent) {
        ShipmentStatusHistory line = shipment.start(agent, clock.instant());
        Shipment saved = shipmentRepository.save(shipment);
        shipmentOutbox.addCreated(line);
        return saved;
    }

    /** Also ends the home delivery that a driver has not started yet. */
    @Transactional
    public Shipment cancel(String trackingNumber, Agent agent) {
        Shipment shipment = changeStatus(trackingNumber, parcel -> parcel.cancel(agent, clock.instant()));
        deliveryTryRepository.findByOpenTrackingNumber(trackingNumber).ifPresent(DeliveryTry::close);
        return shipment;
    }

    @Transactional
    public Shipment handOver(String trackingNumber, Agent agent) {
        return changeStatus(trackingNumber, shipment -> shipment.handOver(agent, clock.instant()));
    }

    @Transactional
    public Shipment sendBack(String trackingNumber, Agent agent) {
        return changeStatus(trackingNumber, shipment -> shipment.sendBack(agent, clock.today(), clock.instant()));
    }

    @Transactional
    public Shipment giveBack(String trackingNumber, Agent agent) {
        Shipment shipment = find(trackingNumber);
        shipment.giveBack(agent, clock.instant());
        log.info("Shipment {} given back to the sender", trackingNumber);
        return shipment;
    }

    private Shipment changeStatus(String trackingNumber, Function<Shipment, ShipmentStatusHistory> change) {
        Shipment shipment = find(trackingNumber);
        shipmentOutbox.addStatusChanged(change.apply(shipment));
        return shipment;
    }

    private Shipment find(String trackingNumber) {
        return shipmentRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new ShipmentNotFoundException(trackingNumber));
    }
}
