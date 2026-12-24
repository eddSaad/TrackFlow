package com.TrackFlow.shipment.dtos.clients;

import com.TrackFlow.shipment.entities.Driver;

import java.util.UUID;

public record DriverResponse(UUID id, String firstName, String lastName) {

    public Driver toDriver() {
        return new Driver(id, firstName + " " + lastName);
    }
}
