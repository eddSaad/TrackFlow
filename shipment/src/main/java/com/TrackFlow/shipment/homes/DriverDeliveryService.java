package com.TrackFlow.shipment.homes;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.delivery.DeliveryDateCalculator;
import com.TrackFlow.shipment.dtos.requests.DeliverRequest;
import com.TrackFlow.shipment.dtos.response.DriverDeliveriesResponse;
import com.TrackFlow.shipment.dtos.response.DriverDeliveriesResponse.ToBringBack;
import com.TrackFlow.shipment.dtos.response.DriverDeliveriesResponse.ToDeliver;
import com.TrackFlow.shipment.dtos.response.DriverDeliveriesResponse.ToTake;
import com.TrackFlow.shipment.entities.DeliveryTry;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.FailureReason;
import com.TrackFlow.shipment.entities.enums.ReceivedBy;
import com.TrackFlow.shipment.events.ShipmentOutbox;
import com.TrackFlow.shipment.exceptions.exceptons.InvalidShipmentException;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentConflictException;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentNotFoundException;
import com.TrackFlow.shipment.repositories.DeliveryTryRepository;
import com.TrackFlow.shipment.security.CurrentUser;
import com.TrackFlow.shipment.security.DeliveryPerson;
import com.TrackFlow.shipment.transport.ParcelCheck;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/** The home deliveries of the logged-in driver. He never sees those of another driver. */
@Slf4j
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('DELIVERY_PERSON')")
public class DriverDeliveryService {

    private final CurrentUser currentUser;
    private final DeliveryTryRepository deliveryTryRepository;
    private final ShipmentOutbox shipmentOutbox;
    private final HomeDeliveryProperties properties;
    private final DeliveryDateCalculator deliveryDateCalculator;
    private final DeliveryClock clock;

    @Transactional(readOnly = true)
    public DriverDeliveriesResponse findAll() {
        List<DeliveryTry> open = deliveryTryRepository.findOpenOfDriver(currentUser.deliveryPerson().id());
        return new DriverDeliveriesResponse(
                open.stream().filter(given -> given.getTakenAt() == null).map(ToTake::from).toList(),
                open.stream().filter(DeliveryTry::isOut).map(ToDeliver::from).toList(),
                open.stream().filter(DeliveryTry::isToBringBack).map(ToBringBack::from).toList());
    }

    @Transactional
    public void take(Set<String> trackingNumbers) {
        DeliveryPerson driver = currentUser.deliveryPerson();
        List<DeliveryTry> taken = deliveryTryRepository.findOpenOfDriver(driver.id()).stream()
                .filter(open -> open.getTakenAt() == null)
                .filter(open -> trackingNumbers.contains(open.getOpenTrackingNumber()))
                .toList();
        ParcelCheck.allFound(trackingNumbers, taken.stream().map(DeliveryTry::getShipment));
        Instant now = clock.instant();
        for (DeliveryTry deliveryTry : taken) {
            deliveryTry.take(now);
            shipmentOutbox.addStatusChanged(deliveryTry.getShipment().leaveForDelivery(driver, now));
        }
        log.info("{} home deliveries taken by the driver {}", taken.size(), driver.id());
    }

    @Transactional
    public void deliver(String trackingNumber, DeliverRequest request) {
        if (request.receivedBy() == ReceivedBy.OTHER && request.name() == null) {
            throw new InvalidShipmentException("name is required when receivedBy is OTHER");
        }
        DeliveryPerson driver = currentUser.deliveryPerson();
        DeliveryTry deliveryTry = findOut(trackingNumber, driver);
        Shipment shipment = deliveryTry.getShipment();
        String receiver = request.receivedBy() == ReceivedBy.OTHER ? request.name() : shipment.getRecipient().name();
        Instant now = clock.instant();
        deliveryTry.deliver(request.receivedBy(), receiver, now);
        shipmentOutbox.addStatusChanged(shipment.deliverAtHome(driver, now));
    }

    /** The parcel stays with the driver. The answer says what happens to it next. */
    @Transactional
    public ToBringBack fail(String trackingNumber, FailureReason reason) {
        DeliveryPerson driver = currentUser.deliveryPerson();
        DeliveryTry deliveryTry = findOut(trackingNumber, driver);
        Instant now = clock.instant();
        deliveryTry.fail(reason, now);
        shipmentOutbox.addStatusChanged(deliveryTry.getShipment().failDelivery(
                reason, properties.maxTries(), deliveryDateCalculator.nextWorkingDay(), driver, now));
        log.info("Home delivery of the shipment {} failed: {}", trackingNumber, reason);
        return ToBringBack.from(deliveryTry);
    }

    private DeliveryTry findOut(String trackingNumber, DeliveryPerson driver) {
        DeliveryTry last = deliveryTryRepository
                .findFirstByShipmentTrackingNumberOrderByGivenAtDesc(trackingNumber)
                .filter(deliveryTry -> deliveryTry.getDriverId().equals(driver.id()))
                .orElseThrow(() -> new ShipmentNotFoundException(trackingNumber));
        if (!last.isOut()) {
            throw new ShipmentConflictException("You are not delivering this parcel now");
        }
        return last;
    }
}
