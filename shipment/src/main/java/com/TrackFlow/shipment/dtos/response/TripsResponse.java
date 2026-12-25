package com.TrackFlow.shipment.dtos.response;

import java.util.List;

/** The parcels waiting for a trip, per city, and the trips started today. */
public record TripsResponse(List<Destination> destinations, List<TripResponse> trips) {

    public record Destination(String cityCode, int distanceKm, List<TripParcelResponse> parcels) {
    }
}
