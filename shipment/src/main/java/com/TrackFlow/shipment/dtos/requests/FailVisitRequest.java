package com.TrackFlow.shipment.dtos.requests;

import com.TrackFlow.shipment.entities.enums.VisitFailure;
import jakarta.validation.constraints.NotNull;

public record FailVisitRequest(@NotNull VisitFailure reason) {
}
