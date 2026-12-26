package com.TrackFlow.payment.security;

import java.util.UUID;

/** The logged-in agent and his agency. */
public record Agent(UUID id, UUID agencyId) {
}
