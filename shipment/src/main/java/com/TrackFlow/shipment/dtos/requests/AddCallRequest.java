package com.TrackFlow.shipment.dtos.requests;

import com.TrackFlow.shipment.entities.enums.CallResult;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AddCallRequest(
        @NotNull CallResult result,
        @Size(max = 200) String note
) {

    public AddCallRequest {
        note = note == null || note.isBlank() ? null : note.trim();
    }
}
