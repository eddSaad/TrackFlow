package com.TrackFlow.shipment.services.implementations;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.entities.DeliveryTry;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.ShipmentStatusHistory;
import com.TrackFlow.shipment.entities.enums.CashType;
import com.TrackFlow.shipment.events.ShipmentOutbox;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentNotFoundException;
import com.TrackFlow.shipment.pricing.PricingProperties;
import com.TrackFlow.shipment.repositories.DeliveryTryRepository;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import com.TrackFlow.shipment.security.Agent;
import com.TrackFlow.shipment.security.DeliveryPerson;
import com.TrackFlow.shipment.security.Employee;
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
        return create(shipment.start(agent, clock.instant()), CashType.SHIPMENT_PAID, agent);
    }

    /** For a parcel that the driver has just collected at the home of its sender. */
    @Transactional
    public Shipment createAtHome(Shipment shipment, DeliveryPerson driver) {
        return create(shipment.startAtHome(driver, clock.instant()), CashType.COLLECTED_AT_HOME, driver);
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

    private Shipment create(ShipmentStatusHistory line, CashType cashType, Employee employee) {
        Shipment shipment = line.getShipment();
        Shipment saved = shipmentRepository.save(shipment);
        shipmentOutbox.addCreated(line);
        shipmentOutbox.addCash(shipment, shipment.payment(cashType), employee, line.getChange().changedAt());
        return saved;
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
