package com.TrackFlow.shipment.transport;

import com.TrackFlow.shipment.dtos.response.DriverTransportResponse;
import com.TrackFlow.shipment.dtos.response.ParcelResponse;
import com.TrackFlow.shipment.entities.Transport;
import com.TrackFlow.shipment.entities.TransportLine;
import com.TrackFlow.shipment.entities.enums.TransportType;
import com.TrackFlow.shipment.repositories.TransportLineRepository;
import com.TrackFlow.shipment.repositories.TransportRepository;
import com.TrackFlow.shipment.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** The round or the trip of the logged-in driver, to read only. */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('DELIVERY_PERSON')")
public class DriverTransportService {

    private final CurrentUser currentUser;
    private final TransportRepository transportRepository;
    private final TransportLineRepository lineRepository;
    private final WaitingParcels waitingParcels;

    /** Empty when the driver is not on the road. */
    @Transactional(readOnly = true)
    public Optional<DriverTransportResponse> findOnRoad() {
        return transportRepository.findByDriverOnRoadId(currentUser.deliveryPerson().id()).map(this::toResponse);
    }

    private DriverTransportResponse toResponse(Transport transport) {
        List<TransportLine> lines = lineRepository.findByTransports(List.of(transport));
        if (transport.getType() == TransportType.TRIP) {
            return DriverTransportResponse.trip(transport,
                    lines.stream().map(line -> ParcelResponse.from(line.getShipment())).toList());
        }
        return DriverTransportResponse.round(transport,
                DriverStops.of(lines, waitingParcels.inAgencies(transport.getStartCityCode())));
    }
}
