package com.TrackFlow.shipment.homes;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.dtos.requests.DriverParcelsRequest;
import com.TrackFlow.shipment.dtos.response.HomeReturnsResponse;
import com.TrackFlow.shipment.dtos.response.HomesResponse;
import com.TrackFlow.shipment.dtos.response.HomesResponse.Parcel;
import com.TrackFlow.shipment.entities.DeliveryTry;
import com.TrackFlow.shipment.entities.Driver;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.NextStepType;
import com.TrackFlow.shipment.events.ShipmentOutbox;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentNotFoundException;
import com.TrackFlow.shipment.repositories.DeliveryTryRepository;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import com.TrackFlow.shipment.security.CurrentUser;
import com.TrackFlow.shipment.security.Dispatcher;
import com.TrackFlow.shipment.transport.DriverResolver;
import com.TrackFlow.shipment.transport.ParcelCheck;
import com.TrackFlow.shipment.transport.WaitingParcels;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** The home deliveries of the city of the logged-in dispatcher. */
@Slf4j
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('DISPATCHER')")
public class HomeDispatchService {

    private final CurrentUser currentUser;
    private final DriverResolver driverResolver;
    private final DeliveryTryStarter deliveryTryStarter;
    private final WaitingParcels waitingParcels;
    private final ShipmentRepository shipmentRepository;
    private final DeliveryTryRepository deliveryTryRepository;
    private final ShipmentOutbox shipmentOutbox;
    private final HomeDeliveryProperties properties;
    private final DeliveryClock clock;

    @Transactional(readOnly = true)
    public HomesResponse findAll() {
        String cityCode = currentUser.dispatcher().cityCode();
        List<DeliveryTry> open = deliveryTryRepository.findOpenInCity(cityCode);
        Set<String> withDriver = open.stream().map(DeliveryTry::getOpenTrackingNumber).collect(Collectors.toSet());
        return new HomesResponse(
                waitingParcels.inWarehouse(cityCode, NextStepType.HOME_DELIVERY).stream()
                        .filter(parcel -> !withDriver.contains(parcel.getTrackingNumber()))
                        .map(Parcel::withoutDriver)
                        .toList(),
                open.stream().filter(given -> given.getTakenAt() == null).map(Parcel::withDriver).toList(),
                open.stream().filter(DeliveryTry::isOut).map(Parcel::withDriver).toList());
    }

    public void give(DriverParcelsRequest request) {
        Dispatcher dispatcher = currentUser.dispatcher();
        Driver driver = driverResolver.resolve(request.driverId(), properties.maxWeightKg().keySet());
        deliveryTryStarter.give(request.trackingNumbers(), driver, dispatcher);
    }

    @Transactional
    public void correctAddress(String trackingNumber, String streetAddress) {
        Shipment shipment = shipmentRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new ShipmentNotFoundException(trackingNumber));
        shipment.correctAddress(streetAddress, currentUser.dispatcher(), clock.instant());
        log.info("Address of the shipment {} corrected", trackingNumber);
    }

    @Transactional(readOnly = true)
    public List<HomeReturnsResponse> findReturns() {
        return deliveryTryRepository.findOpenInCity(currentUser.dispatcher().cityCode()).stream()
                .filter(DeliveryTry::isToBringBack)
                .collect(Collectors.groupingBy(DeliveryTry::getDriverId)).values().stream()
                .map(HomeReturnsResponse::from)
                .sorted(Comparator.comparing(returns -> returns.driver().name()))
                .toList();
    }

    /** The parcels that are not in the request stay with their driver. */
    @Transactional
    public void confirmReturns(DriverParcelsRequest request) {
        Dispatcher dispatcher = currentUser.dispatcher();
        List<DeliveryTry> returned = deliveryTryRepository.findOpenOfDriver(request.driverId()).stream()
                .filter(open -> open.getCityCode().equals(dispatcher.cityCode()))
                .filter(DeliveryTry::isToBringBack)
                .filter(open -> request.trackingNumbers().contains(open.getOpenTrackingNumber()))
                .toList();
        ParcelCheck.allFound(request.trackingNumbers(), returned.stream().map(DeliveryTry::getShipment));
        Instant now = clock.instant();
        for (DeliveryTry deliveryTry : returned) {
            deliveryTry.confirmReturn(dispatcher, now);
            deliveryTry.getShipment().arriveAtWarehouse(dispatcher.cityCode(), dispatcher, now)
                    .ifPresent(shipmentOutbox::addStatusChanged);
        }
        log.info("{} home deliveries back from the driver {}", returned.size(), request.driverId());
    }
}
