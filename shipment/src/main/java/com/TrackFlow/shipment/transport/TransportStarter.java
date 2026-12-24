package com.TrackFlow.shipment.transport;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.dtos.response.RoundResponse;
import com.TrackFlow.shipment.dtos.response.TripResponse;
import com.TrackFlow.shipment.entities.Driver;
import com.TrackFlow.shipment.entities.NextStep;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.Transport;
import com.TrackFlow.shipment.entities.TransportLine;
import com.TrackFlow.shipment.entities.enums.LineDirection;
import com.TrackFlow.shipment.entities.enums.NextStepType;
import com.TrackFlow.shipment.events.ShipmentOutbox;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentConflictException;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import com.TrackFlow.shipment.repositories.TransportLineRepository;
import com.TrackFlow.shipment.repositories.TransportRepository;
import com.TrackFlow.shipment.security.Dispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.List;
import java.util.Set;

/** Saves a transport and its parcels in one short transaction. The driver is checked in identity before. */
@Slf4j
@Component
@RequiredArgsConstructor
public class TransportStarter {

    private final TransportRepository transportRepository;
    private final TransportLineRepository lineRepository;
    private final ShipmentRepository shipmentRepository;
    private final WaitingParcels waitingParcels;
    private final ShipmentOutbox shipmentOutbox;
    private final DeliveryClock clock;

    /** Loads all the parcels of the warehouse that go to an agency of the city. */
    @Transactional
    public RoundResponse startRound(LocalTime time, Driver driver, Dispatcher dispatcher) {
        checkFree(driver);
        Transport round = Transport.round(dispatcher, driver, clock.today().atTime(time), clock.instant());
        if (transportRepository.existsByRoundKey(round.getRoundKey())) {
            throw new ShipmentConflictException("A round was already started for this time");
        }
        transportRepository.save(round);

        List<TransportLine> lines = waitingParcels.inWarehouse(dispatcher.cityCode(), NextStepType.ROUND).stream()
                .map(parcel -> new TransportLine(round, parcel, LineDirection.TO_AGENCY,
                        parcel.nextStep().target(), round.getDeparture()))
                .toList();
        lines.forEach(line -> line.getShipment().leaveOnRound());
        lineRepository.saveAll(lines);
        log.info("Round {} started with {} parcels", round.getId(), lines.size());
        return RoundResponse.started(round, AgencyStops.ofLines(lines));
    }

    @Transactional
    public TripResponse startTrip(String destinationCityCode, Set<String> trackingNumbers,
                                  Driver driver, Dispatcher dispatcher) {
        checkFree(driver);
        List<Shipment> parcels = shipmentRepository.findByTrackingNumberInOrderByTrackingNumber(trackingNumbers);
        ParcelCheck.allFound(trackingNumbers, parcels.stream()
                .filter(parcel -> parcel.getLocation().isWarehouseOf(dispatcher.cityCode()))
                .filter(parcel -> isTripTo(destinationCityCode, parcel.nextStep())));

        Transport trip = transportRepository.save(
                Transport.trip(dispatcher, driver, destinationCityCode, clock.instant()));
        List<TransportLine> lines = parcels.stream()
                .map(parcel -> new TransportLine(trip, parcel, LineDirection.TO_CITY, null, trip.getDeparture()))
                .toList();
        lineRepository.saveAll(lines);
        parcels.forEach(parcel -> parcel.leaveOnTrip(destinationCityCode, dispatcher, trip.getDeparture())
                .ifPresent(shipmentOutbox::addStatusChanged));
        log.info("Trip {} to {} started with {} parcels", trip.getId(), destinationCityCode, lines.size());
        return TripResponse.from(trip, lines);
    }

    private boolean isTripTo(String cityCode, NextStep step) {
        return step.type() == NextStepType.TRIP && step.target().cityCode().equals(cityCode);
    }

    private void checkFree(Driver driver) {
        if (transportRepository.existsByDriverOnRoadId(driver.id())) {
            throw new ShipmentConflictException("The driver is already on the road");
        }
    }
}
