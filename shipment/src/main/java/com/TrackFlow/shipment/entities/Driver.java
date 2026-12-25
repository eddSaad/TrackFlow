package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.entities.enums.DriverType;

import java.util.UUID;

/** A driver checked in the identity service. */
public record Driver(UUID id, String name, DriverType type) {
}
