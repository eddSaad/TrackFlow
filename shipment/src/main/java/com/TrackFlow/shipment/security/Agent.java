package com.TrackFlow.shipment.security;

import java.util.UUID;

/** The logged-in agent. The agency and its city are null when no agency is assigned to him. */
public record Agent(UUID id, String name, UUID agencyId, String cityCode) implements Employee {
}
