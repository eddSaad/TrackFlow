package com.TrackFlow.shipment.dtos.requests;

import com.TrackFlow.shipment.dtos.entitiesDTO.CustomerDTO;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.entities.enums.HalfDay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

/** The street address is the one of the recipient, only for a HOME delivery. */
public record CreateCollectionRequest(
        @NotNull UUID requestId,
        @NotNull @Valid CustomerDTO sender,
        @NotBlank @Size(max = 255) String collectionAddress,
        @NotNull @Valid RecipientRequest recipient,
        @NotNull UUID destinationAgencyId,
        @NotNull DeliveryMode deliveryMode,
        @Size(max = 255) String streetAddress,
        @NotNull LocalDate visitDay,
        @NotNull HalfDay halfDay,
        @NotNull Boolean moreThan20Kg
) {
    public CreateCollectionRequest {
        collectionAddress = collectionAddress == null ? null : collectionAddress.trim();
        streetAddress = streetAddress == null || streetAddress.isBlank() ? null : streetAddress.trim();
    }
}
