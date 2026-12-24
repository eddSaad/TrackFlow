package com.TrackFlow.shipment.services.implementations;

import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.ShipmentStatusHistory;
import com.TrackFlow.shipment.entities.StatusChange;
import com.TrackFlow.shipment.entities.enums.ShipmentStatus;
import com.TrackFlow.shipment.events.ShipmentOutbox;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentNotFoundException;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import com.TrackFlow.shipment.security.Agent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/** Saves a shipment, its history and its event in one short transaction. No other service is called here. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ShipmentWriter {

    private final ShipmentRepository shipmentRepository;
    private final ShipmentOutbox shipmentOutbox;
    private final Clock clock;

    @Transactional
    public Shipment create(Shipment shipment, Agent agent) {
        ShipmentStatusHistory line = shipment.start(ShipmentStatus.RECEIVED_AT_AGENCY, changeAtOrigin(shipment, agent));
        Shipment saved = shipmentRepository.save(shipment);
        shipmentOutbox.addCreated(line);
        return saved;
    }

    @Transactional
    public Shipment cancel(String trackingNumber, Agent agent) {
        Shipment shipment = shipmentRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new ShipmentNotFoundException(trackingNumber));
        if (!shipment.isFromAgencyOf(agent)) {
            throw new AccessDeniedException("Only an agent of the origin agency can cancel this shipment");
        }
        ShipmentStatusHistory line = shipment.moveTo(ShipmentStatus.CANCELED, changeAtOrigin(shipment, agent));
        shipmentOutbox.addStatusChanged(line);
        log.info("Shipment {} status changed: {} -> {}", trackingNumber, line.getFromStatus(), line.getToStatus());
        return shipment;
    }

    private StatusChange changeAtOrigin(Shipment shipment, Agent agent) {
        return StatusChange.at(shipment.getOrigin(), agent, clock.instant());
    }
}
