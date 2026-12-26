package com.TrackFlow.shipment.services.implementations;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.entities.DeliveryTry;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.ShipmentStatusHistory;
import com.TrackFlow.shipment.events.ShipmentOutbox;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentNotFoundException;
import com.TrackFlow.shipment.pricing.PricingProperties;
import com.TrackFlow.shipment.repositories.DeliveryTryRepository;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import com.TrackFlow.shipment.security.Agent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.function.Function;

/** Saves a shipment, its history and its event in one short transaction. No other service is called here. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ShipmentWriter {

    private final ShipmentRepository shipmentRepository;
    private final DeliveryTryRepository deliveryTryRepository;
    private final ShipmentOutbox shipmentOutbox;
    private final PricingProperties pricingProperties;
    private final DeliveryClock clock;

    @Transactional
    public Shipment create(Shipment shipment, Agent agent) {
        ShipmentStatusHistory line = shipment.start(agent, clock.instant());
        Shipment saved = shipmentRepository.save(shipment);
        shipmentOutbox.addCreated(line);
        shipmentOutbox.addCash(shipment, shipment.payment(), agent, line.getChange().changedAt());
        return saved;
    }

    /** Also ends the home delivery that a driver has not started yet. */
    @Transactional
    public Shipment cancel(String trackingNumber, BigDecimal refund, Agent agent) {
        Shipment shipment = changeStatus(trackingNumber, parcel ->
                parcel.cancel(refund, pricingProperties.warehouseCancelFee(), agent, clock.instant()));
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

    /** The only moment when a refund or a return fee is paid. */
    @Transactional
    public Shipment giveBack(String trackingNumber, BigDecimal amount, Agent agent) {
        Shipment shipment = find(trackingNumber);
        Instant now = clock.instant();
        shipmentOutbox.addCash(shipment, shipment.giveBack(amount, agent, now), agent, now);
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
