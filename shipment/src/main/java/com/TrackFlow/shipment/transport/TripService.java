package com.TrackFlow.shipment.transport;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.dtos.requests.StartTripRequest;
import com.TrackFlow.shipment.dtos.response.TripParcelResponse;
import com.TrackFlow.shipment.dtos.response.TripResponse;
import com.TrackFlow.shipment.dtos.response.TripsResponse;
import com.TrackFlow.shipment.dtos.response.TripsResponse.Destination;
import com.TrackFlow.shipment.entities.Driver;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.Transport;
import com.TrackFlow.shipment.entities.enums.DriverType;
import com.TrackFlow.shipment.entities.enums.NextStepType;
import com.TrackFlow.shipment.entities.enums.TransportType;
import com.TrackFlow.shipment.repositories.TransportRepository;
import com.TrackFlow.shipment.security.CurrentUser;
import com.TrackFlow.shipment.security.Dispatcher;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('DISPATCHER')")
public class TripService {

    private final CurrentUser currentUser;
    private final DriverResolver driverResolver;
    private final TransportStarter transportStarter;
    private final TransportRepository transportRepository;
    private final TransportLines transportLines;
    private final WaitingParcels waitingParcels;
    private final DeliveryClock clock;

    @Transactional(readOnly = true)
    public TripsResponse findToday() {
        String cityCode = currentUser.dispatcher().cityCode();
        return new TripsResponse(findDestinations(cityCode), findStarted(cityCode));
    }

    public TripResponse start(StartTripRequest request) {
        Dispatcher dispatcher = currentUser.dispatcher();
        Driver driver = driverResolver.resolve(request.driverId(), Set.of(DriverType.INTERCITY));
        return transportStarter.startTrip(
                request.destinationCityCode(), request.trackingNumbers(), driver, dispatcher);
    }

    private List<Destination> findDestinations(String cityCode) {
        return waitingParcels.inWarehouse(cityCode, NextStepType.TRIP).stream()
                .collect(Collectors.groupingBy(parcel -> parcel.nextStep().target().cityCode(), TreeMap::new,
                        Collectors.toList()))
                .entrySet().stream()
                .map(destination -> toDestination(destination.getKey(), destination.getValue()))
                .toList();
    }

    // A trip always links the two cities of its parcels, so their distance is the one of the trip
    private Destination toDestination(String cityCode, List<Shipment> parcels) {
        return new Destination(cityCode, parcels.getFirst().getDistanceKm(),
                parcels.stream().map(TripParcelResponse::from).toList());
    }

    private List<TripResponse> findStarted(String cityCode) {
        List<Transport> trips = transportRepository
                .findByTypeAndStartCityCodeAndDepartureGreaterThanEqualOrderByDeparture(
                        TransportType.TRIP, cityCode, clock.startOfToday());
        return transportLines.of(trips).entrySet().stream()
                .map(trip -> TripResponse.from(trip.getKey(), trip.getValue()))
                .toList();
    }
}
