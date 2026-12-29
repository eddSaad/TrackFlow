package com.TrackFlow.shipment.collections;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.entities.CollectionRequest;
import com.TrackFlow.shipment.entities.Driver;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.DriverType;
import com.TrackFlow.shipment.exceptions.exceptons.CollectionConflictException;
import com.TrackFlow.shipment.exceptions.exceptons.CollectionNotFoundException;
import com.TrackFlow.shipment.repositories.CollectionRequestRepository;
import com.TrackFlow.shipment.security.DeliveryPerson;
import com.TrackFlow.shipment.security.Dispatcher;
import com.TrackFlow.shipment.services.implementations.ShipmentWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Changes collection requests in one short transaction, after the calls to the other services. */
@Slf4j
@Component
@RequiredArgsConstructor
public class CollectionWriter {

    private final CollectionRequestRepository collectionRepository;
    private final ShipmentWriter shipmentWriter;
    private final DeliveryClock clock;

    /** All or nothing. */
    @Transactional
    public void give(Set<UUID> ids, Driver driver, Dispatcher dispatcher) {
        List<CollectionRequest> requests = collectionRepository.findByIdInOrderById(ids).stream()
                .filter(request -> request.isPlannedIn(dispatcher.cityCode()))
                .toList();
        checkAllFound(ids, requests);
        checkWeight(requests, driver);
        requests.forEach(request -> request.giveTo(driver));
        log.info("{} collections given to the driver {}", requests.size(), driver.id());
    }

    /** Creates the shipment, or returns the first one when the driver has already collected this parcel. */
    @Transactional
    public Shipment collect(UUID id, Shipment shipment, DeliveryPerson driver) {
        CollectionRequest request = collectionRepository.findOfDriver(id, driver.id())
                .orElseThrow(() -> new CollectionNotFoundException(id));
        if (request.isCollected()) {
            return request.getShipment();
        }
        Shipment saved = shipmentWriter.createAtHome(shipment, driver);
        request.collect(saved, clock.instant());
        return saved;
    }

    private static void checkAllFound(Set<UUID> ids, List<CollectionRequest> found) {
        Set<UUID> refused = new HashSet<>(ids);
        found.forEach(request -> refused.remove(request.getId()));
        if (!refused.isEmpty()) {
            throw new CollectionConflictException("These requests cannot be given anymore", refused.stream().sorted().toList());
        }
    }

    private static void checkWeight(List<CollectionRequest> requests, Driver driver) {
        if (driver.type() != DriverType.MOTORBIKE) {
            return;
        }
        List<UUID> tooHeavy = requests.stream()
                .filter(CollectionRequest::isMoreThan20Kg)
                .map(CollectionRequest::getId)
                .toList();
        if (!tooHeavy.isEmpty()) {
            throw new CollectionConflictException("These parcels are too heavy for a motorbike", tooHeavy);
        }
    }
}
