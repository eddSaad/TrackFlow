package com.TrackFlow.shipment.dtos.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CorrectAddressRequest(@NotBlank @Size(max = 255) String streetAddress) {

    public CorrectAddressRequest {
        streetAddress = streetAddress == null ? null : streetAddress.trim();
    }
}
