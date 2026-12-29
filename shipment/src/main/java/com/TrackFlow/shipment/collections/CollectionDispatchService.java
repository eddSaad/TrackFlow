package com.TrackFlow.shipment.collections;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.dtos.requests.GiveCollectionsRequest;
import com.TrackFlow.shipment.dtos.requests.ReceiveCollectionsRequest;
import com.TrackFlow.shipment.dtos.response.CityCollectionsResponse;
import com.TrackFlow.shipment.dtos.response.CityCollectionsResponse.DriverParcels;
import com.TrackFlow.shipment.dtos.response.CityCollectionsResponse.Visit;
import com.TrackFlow.shipment.entities.CollectionRequest;
import com.TrackFlow.shipment.entities.Driver;
import com.TrackFlow.shipment.entities.enums.CollectionState;
import com.TrackFlow.shipment.events.ShipmentOutbox;
import com.TrackFlow.shipment.exceptions.exceptons.WrongAmountException;
import com.TrackFlow.shipment.homes.HomeDeliveryProperties;
import com.TrackFlow.shipment.repositories.CollectionRequestRepository;
import com.TrackFlow.shipment.security.CurrentUser;
import com.TrackFlow.shipment.security.Dispatcher;
import com.TrackFlow.shipment.transport.DriverResolver;
import com.TrackFlow.shipment.transport.ParcelCheck;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** The collections at home in the city of the logged-in dispatcher. */
@Slf4j
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('DISPATCHER')")
public class CollectionDispatchService {

    private final CurrentUser currentUser;
    private final DriverResolver driverResolver;
    private final CollectionWriter collectionWriter;
    private final CollectionRequestRepository collectionRepository;
    private final VisitCalendar visitCalendar;
    private final ShipmentOutbox shipmentOutbox;
    private final HomeDeliveryProperties homeDeliveryProperties;
    private final DeliveryClock clock;

    @Transactional(readOnly = true)
    public CityCollectionsResponse findAll() {
        String cityCode = currentUser.dispatcher().cityCode();
        List<CollectionRequest> planned =
                collectionRepository.findByOriginCityCodeAndState(cityCode, CollectionState.PLANNED);
        return new CityCollectionsResponse(
                toVisits(planned, request -> request.getDriver() == null),
                toVisits(planned, request -> request.getDriver() != null),
                findToReceive(cityCode));
    }

    public void give(GiveCollectionsRequest request) {
        Dispatcher dispatcher = currentUser.dispatcher();
        Driver driver = driverResolver.resolve(
                request.driverId(), homeDeliveryProperties.maxWeightKg().keySet());
        collectionWriter.give(request.collectionIds(), driver, dispatcher);
    }

    /** The parcels that are not in the request stay in the name of their driver. */
    @Transactional
    public void receive(ReceiveCollectionsRequest request) {
        Dispatcher dispatcher = currentUser.dispatcher();
        List<CollectionRequest> received = collectionRepository.findToReceiveInCity(dispatcher.cityCode()).stream()
                .filter(collected -> collected.getDriver().id().equals(request.driverId()))
                .filter(collected -> request.trackingNumbers().contains(collected.getShipment().getTrackingNumber()))
                .toList();
        ParcelCheck.allFound(request.trackingNumbers(), received.stream().map(CollectionRequest::getShipment));
        WrongAmountException.throwIfDifferent(request.cashReceived(), CollectionRequest.totalCash(received));
        Instant now = clock.instant();
        for (CollectionRequest collected : received) {
            collected.receive(dispatcher, now);
            collected.getShipment().arriveAtWarehouse(dispatcher.cityCode(), dispatcher, now)
                    .ifPresent(shipmentOutbox::addStatusChanged);
        }
        log.info("{} collected parcels and {} MAD received from the driver {}",
                received.size(), request.cashReceived(), request.driverId());
    }

    private List<Visit> toVisits(List<CollectionRequest> planned, Predicate<CollectionRequest> filter) {
        return planned.stream()
                .filter(filter)
                .sorted(CollectionRequest.BY_VISIT)
                .map(request -> Visit.from(
                        request, visitCalendar.isOver(request.getVisitDay(), request.getHalfDay())))
                .toList();
    }

    private List<DriverParcels> findToReceive(String cityCode) {
        return collectionRepository.findToReceiveInCity(cityCode).stream()
                .sorted(CollectionRequest.BY_VISIT)
                .collect(Collectors.groupingBy(collected -> collected.getDriver().id())).values().stream()
                .map(DriverParcels::from)
                .sorted(Comparator.comparing(parcels -> parcels.driver().name()))
                .toList();
    }
}
