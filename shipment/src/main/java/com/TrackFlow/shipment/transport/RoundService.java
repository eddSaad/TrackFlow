package com.TrackFlow.shipment.transport;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.dtos.requests.StartRoundRequest;
import com.TrackFlow.shipment.dtos.response.RoundResponse;
import com.TrackFlow.shipment.entities.Driver;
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

import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('DISPATCHER')")
public class RoundService {

    private final CurrentUser currentUser;
    private final DriverResolver driverResolver;
    private final TransportStarter transportStarter;
    private final TransportRepository transportRepository;
    private final TransportLines transportLines;
    private final WaitingParcels waitingParcels;
    private final RoundProperties roundProperties;
    private final DeliveryClock clock;

    /** The rounds started today, and the planned times that still need one. */
    @Transactional(readOnly = true)
    public List<RoundResponse> findToday() {
        String cityCode = currentUser.dispatcher().cityCode();
        List<RoundResponse> started = findStarted(cityCode);
        return Stream.concat(started.stream(), findToPrepare(cityCode, started).stream())
                .sorted(Comparator.comparing(RoundResponse::time))
                .toList();
    }

    public RoundResponse start(StartRoundRequest request) {
        Dispatcher dispatcher = currentUser.dispatcher();
        Driver driver = driverResolver.resolve(request.driverId(), Set.of(DriverType.VAN));
        return transportStarter.startRound(request.time(), driver, dispatcher);
    }

    private List<RoundResponse> findStarted(String cityCode) {
        List<Transport> rounds = transportRepository
                .findByTypeAndStartCityCodeAndDepartureGreaterThanEqualOrderByDeparture(
                        TransportType.ROUND, cityCode, clock.startOfToday());
        return transportLines.of(rounds).entrySet().stream()
                .map(round -> RoundResponse.started(round.getKey(), AgencyStops.ofLines(round.getValue())))
                .toList();
    }

    /** Only the first one has the parcels that wait now. */
    private List<RoundResponse> findToPrepare(String cityCode, List<RoundResponse> started) {
        Set<LocalTime> startedTimes = started.stream().map(RoundResponse::time).collect(Collectors.toSet());
        List<LocalTime> times = roundProperties.plannedTimesOf(clock.today()).stream()
                .filter(time -> !startedTimes.contains(time))
                .sorted()
                .toList();
        if (times.isEmpty()) {
            return List.of();
        }
        RoundResponse next = RoundResponse.toPrepare(times.getFirst(), AgencyStops.ofWaiting(
                waitingParcels.inWarehouse(cityCode, NextStepType.ROUND), waitingParcels.inAgencies(cityCode)));
        return Stream.concat(Stream.of(next),
                times.stream().skip(1).map(time -> RoundResponse.toPrepare(time, List.of()))).toList();
    }
}
