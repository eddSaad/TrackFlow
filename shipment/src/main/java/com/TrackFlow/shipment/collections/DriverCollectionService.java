package com.TrackFlow.shipment.collections;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.dtos.requests.CollectParcelRequest;
import com.TrackFlow.shipment.dtos.response.CollectResponse;
import com.TrackFlow.shipment.dtos.response.CollectedParcelResponse;
import com.TrackFlow.shipment.dtos.response.DriverCollectionsResponse;
import com.TrackFlow.shipment.dtos.response.DriverCollectionsResponse.PlannedVisit;
import com.TrackFlow.shipment.dtos.response.FailedVisitResponse;
import com.TrackFlow.shipment.dtos.response.QuoteResponse;
import com.TrackFlow.shipment.entities.CollectionRequest;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.VisitFailure;
import com.TrackFlow.shipment.exceptions.exceptons.CollectionNotFoundException;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentConflictException;
import com.TrackFlow.shipment.exceptions.exceptons.WrongAmountException;
import com.TrackFlow.shipment.homes.HomeDeliveryProperties;
import com.TrackFlow.shipment.repositories.CollectionRequestRepository;
import com.TrackFlow.shipment.security.CurrentUser;
import com.TrackFlow.shipment.security.DeliveryPerson;
import com.TrackFlow.shipment.services.implementations.NewShipmentSaver;
import com.TrackFlow.shipment.services.implementations.ShipmentFactory;
import com.TrackFlow.shipment.services.implementations.ShipmentQuoter;
import com.TrackFlow.shipment.services.implementations.ShipmentQuoter.Quote;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** The visits of the logged-in driver. He never sees those of another driver. */
@Slf4j
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('DELIVERY_PERSON')")
public class DriverCollectionService {

    private final CurrentUser currentUser;
    private final CollectionRequestRepository collectionRepository;
    private final CollectionWriter collectionWriter;
    private final VisitCalendar visitCalendar;
    private final ShipmentQuoter shipmentQuoter;
    private final ShipmentFactory shipmentFactory;
    private final NewShipmentSaver newShipmentSaver;
    private final CollectionProperties properties;
    private final HomeDeliveryProperties homeDeliveryProperties;
    private final DeliveryClock clock;

    @Transactional(readOnly = true)
    public DriverCollectionsResponse findAll() {
        List<CollectionRequest> open = collectionRepository.findOpenOfDriver(currentUser.deliveryPerson().id()).stream()
                .sorted(CollectionRequest.BY_VISIT)
                .toList();
        List<CollectionRequest> collected = open.stream().filter(CollectionRequest::isCollected).toList();
        return new DriverCollectionsResponse(
                open.stream()
                        .filter(request -> !request.isCollected())
                        .map(request -> PlannedVisit.from(
                                request, visitCalendar.isOver(request.getVisitDay(), request.getHalfDay())))
                        .toList(),
                collected.stream().map(CollectedParcelResponse::from).toList(),
                CollectionRequest.totalCash(collected));
    }

    /** No transaction, because the network service is called here. */
    public QuoteResponse quote(UUID id, BigDecimal weightKg) {
        CollectionRequest request = find(id, currentUser.deliveryPerson());
        return QuoteResponse.from(quote(request, weightKg));
    }

    /** No transaction, because the network service is called here. The same visit collected twice gives one shipment. */
    public CollectResponse collect(UUID id, CollectParcelRequest parcel) {
        DeliveryPerson driver = currentUser.deliveryPerson();
        CollectionRequest request = find(id, driver);
        if (request.isCollected()) {
            log.info("Collection {} already done, first shipment returned", id);
            return CollectResponse.from(request.getShipment());
        }
        Quote quote = quote(request, parcel.weightKg());
        WrongAmountException.throwIfDifferent(parcel.cashReceived(), quote.price().total());
        Shipment shipment = newShipmentSaver.save(
                () -> shipmentFactory.build(request, parcel.weightKg(), quote, driver),
                newShipment -> collectionWriter.collect(id, newShipment, driver)).shipment();
        return CollectResponse.from(shipment);
    }

    @Transactional
    public FailedVisitResponse fail(UUID id, VisitFailure reason) {
        CollectionRequest request = find(id, currentUser.deliveryPerson());
        request.failVisit(reason, properties.maxVisits(), clock.instant());
        log.info("Visit of the collection {} failed: {}, now {}", id, reason, request.getState());
        return FailedVisitResponse.from(request);
    }

    private Quote quote(CollectionRequest request, BigDecimal weightKg) {
        request.checkPlanned();
        if (homeDeliveryProperties.isTooHeavy(weightKg, request.getDriver().type())) {
            throw new ShipmentConflictException("The parcel is too heavy for you");
        }
        return shipmentQuoter.quote(request.getOrigin().agencyId(), request.getDestination().agencyId(),
                request.getDeliveryMode(), weightKg, true);
    }

    private CollectionRequest find(UUID id, DeliveryPerson driver) {
        return collectionRepository.findOfDriver(id, driver.id())
                .orElseThrow(() -> new CollectionNotFoundException(id));
    }
}
