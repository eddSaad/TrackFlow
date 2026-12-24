package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.Transport;

import java.util.UUID;

public record DriverResponse(UUID id, String name) {

    public static DriverResponse of(Transport transport) {
        return new DriverResponse(transport.getDriverId(), transport.getDriverName());
    }
}
