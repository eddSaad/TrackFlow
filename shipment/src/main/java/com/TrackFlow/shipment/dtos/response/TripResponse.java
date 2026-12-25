package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.Transport;
import com.TrackFlow.shipment.entities.TransportLine;
import com.TrackFlow.shipment.entities.enums.TransportState;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TripResponse(
        UUID id,
        String destinationCityCode,
        TransportState state,
        Instant departure,
        DriverResponse driver,
        List<TripParcelResponse> parcels
) {

    public static TripResponse from(Transport trip, List<TransportLine> lines) {
        return new TripResponse(trip.getId(), trip.getDestinationCityCode(), trip.state(), trip.getDeparture(),
                DriverResponse.of(trip), lines.stream().map(line -> TripParcelResponse.from(line.getShipment())).toList());
    }
}
