package com.TrackFlow.shipment.dtos.requests;

import com.TrackFlow.shipment.entities.enums.ReceivedBy;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The name is only for OTHER. */
public record DeliverRequest(
        @NotNull ReceivedBy receivedBy,
        @Size(max = 100) String name
) {

    public DeliverRequest {
        name = receivedBy != ReceivedBy.OTHER || name == null || name.isBlank() ? null : name.trim();
    }
}
