package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.DeliveryTry;
import com.TrackFlow.shipment.entities.Driver;
import com.TrackFlow.shipment.entities.Transport;

import java.util.UUID;

public record DriverResponse(UUID id, String name) {

    public static DriverResponse of(Transport transport) {
        return new DriverResponse(transport.getDriverId(), transport.getDriverName());
    }

    public static DriverResponse of(DeliveryTry deliveryTry) {
        return new DriverResponse(deliveryTry.getDriverId(), deliveryTry.getDriverName());
    }

    public static DriverResponse of(Driver driver) {
        return new DriverResponse(driver.id(), driver.name());
    }
}
