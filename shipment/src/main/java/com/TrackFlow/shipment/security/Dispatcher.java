package com.TrackFlow.shipment.security;

import java.util.UUID;

/** The logged-in dispatcher and the city where he works. */
public record Dispatcher(UUID id, String name, String cityCode) implements Employee {
}
