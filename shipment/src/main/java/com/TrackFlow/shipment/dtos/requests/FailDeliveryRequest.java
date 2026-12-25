package com.TrackFlow.shipment.dtos.requests;

import com.TrackFlow.shipment.entities.enums.FailureReason;
import jakarta.validation.constraints.NotNull;

public record FailDeliveryRequest(@NotNull FailureReason reason) {
}
