package com.TrackFlow.identity.dtos.response;

import com.TrackFlow.identity.entities.enums.DriverType;

import java.util.UUID;

public record DriverResponse(UUID id, String firstName, String lastName, DriverType driverType) {
}
