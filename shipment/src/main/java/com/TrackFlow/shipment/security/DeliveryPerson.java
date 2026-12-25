package com.TrackFlow.shipment.security;

import java.util.UUID;

/** The logged-in driver. */
public record DeliveryPerson(UUID id, String name) implements Employee {
}
