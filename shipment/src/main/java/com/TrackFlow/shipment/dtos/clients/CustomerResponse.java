package com.TrackFlow.shipment.dtos.clients;

import java.util.UUID;

/** The email is null when the customer has none. */
public record CustomerResponse(UUID customerId, String firstName, String lastName, String phone, String email) {
}
