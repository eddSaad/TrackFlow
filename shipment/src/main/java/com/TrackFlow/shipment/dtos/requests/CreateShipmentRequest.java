package com.TrackFlow.shipment.dtos.requests;

import com.TrackFlow.shipment.dtos.entitiesDTO.CustomerDTO;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.validation.Amount;
import com.TrackFlow.shipment.validation.WeightKg;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateShipmentRequest(
        @NotNull UUID requestId,
        @NotNull @Valid CustomerDTO sender,
        @NotNull @Valid RecipientRequest recipient,
        @NotNull UUID destinationAgencyId,
        @NotNull DeliveryMode deliveryMode,
        @Size(max = 255) String streetAddress,
        @NotNull @WeightKg BigDecimal weightKg,
        @NotNull @Amount BigDecimal cashReceived
) {
    public CreateShipmentRequest {
        streetAddress = streetAddress == null || streetAddress.isBlank() ? null : streetAddress.trim();
    }
}
