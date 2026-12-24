package com.TrackFlow.shipment.entities;

import java.util.UUID;

/** A driver checked in the identity service. */
public record Driver(UUID id, String name) {
}
