package com.TrackFlow.shipment.dtos.clients;

import com.TrackFlow.shipment.entities.Driver;
import com.TrackFlow.shipment.entities.enums.DriverType;

import java.util.UUID;

public record DriverResponse(UUID id, String firstName, String lastName, DriverType driverType) {

    public Driver toDriver() {
        return new Driver(id, firstName + " " + lastName, driverType);
    }
}
