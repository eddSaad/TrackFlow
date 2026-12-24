package com.TrackFlow.shipment.dtos.clients;

import java.util.UUID;

public record CustomerResponse(UUID customerId, String firstName, String lastName, String phone) {
}
