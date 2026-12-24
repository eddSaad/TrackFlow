package com.TrackFlow.shipment.dtos.requests;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;
import java.util.UUID;

/** One of the planned times, or another time of today. */
public record StartRoundRequest(
        @NotNull @JsonFormat(pattern = "HH:mm") LocalTime time,
        @NotNull UUID driverId
) {
}
