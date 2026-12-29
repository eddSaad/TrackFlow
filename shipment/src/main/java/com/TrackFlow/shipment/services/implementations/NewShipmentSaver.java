package com.TrackFlow.shipment.services.implementations;

import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/** Saves one shipment for each requestId, and tries a new tracking number when the first one is already used. */
@Slf4j
@Component
@RequiredArgsConstructor
public class NewShipmentSaver {

    private static final int MAX_CREATION_TRIES = 3;

    private final ShipmentRepository shipmentRepository;

    /**
     * @param newShipment builds the shipment, with another tracking number each time
     * @param write       saves it in its own transaction
     */
    public SavedShipment save(Supplier<Shipment> newShipment, UnaryOperator<Shipment> write) {
        for (int tryNumber = 1; ; tryNumber++) {
            Shipment shipment = newShipment.get();
            try {
                Shipment saved = write.apply(shipment);
                log.info("Shipment created: {}", saved.getTrackingNumber());
                return new SavedShipment(saved, true);
            } catch (DataIntegrityViolationException e) {
                // A simultaneous identical request was saved first
                Optional<Shipment> first = shipmentRepository.findByRequestId(shipment.getRequestId());
                if (first.isPresent()) {
                    return new SavedShipment(first.get(), false);
                }
                if (tryNumber == MAX_CREATION_TRIES || !shipmentRepository.existsById(shipment.getTrackingNumber())) {
                    throw e;
                }
                log.warn("Tracking number already used: {}, trying a new one", shipment.getTrackingNumber());
            }
        }
    }

    /** isNew is false when the same request was already saved. */
    public record SavedShipment(Shipment shipment, boolean isNew) {
    }
}
