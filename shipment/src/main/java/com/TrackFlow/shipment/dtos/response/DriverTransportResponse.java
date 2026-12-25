package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.Transport;
import com.TrackFlow.shipment.entities.enums.TransportType;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** The transport of a driver on the road. A round has a time and agencies, a trip has a destination and parcels. */
public record DriverTransportResponse(
        TransportType type,
        Instant departure,
        LocalDateTime scheduledAt,
        List<Stop> agencies,
        String destinationCityCode,
        List<ParcelResponse> parcels
) {

    /** What the driver must still leave, has left, can pick up, and has taken at an agency. */
    public record Stop(
            UUID agencyId,
            String agencyName,
            List<ParcelResponse> toLeave,
            List<ParcelResponse> left,
            List<ParcelResponse> toPickUp,
            List<ParcelResponse> taken
    ) {
    }

    public static DriverTransportResponse round(Transport round, List<Stop> agencies) {
        return new DriverTransportResponse(round.getType(), round.getDeparture(), round.getScheduledAt(),
                agencies, null, List.of());
    }

    public static DriverTransportResponse trip(Transport trip, List<ParcelResponse> parcels) {
        return new DriverTransportResponse(trip.getType(), trip.getDeparture(), null,
                List.of(), trip.getDestinationCityCode(), parcels);
    }
}
