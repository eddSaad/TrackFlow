package com.TrackFlow.payment.events;

import com.TrackFlow.payment.entities.enums.CashType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Sent by the shipment service for each amount received or given back. */
public record CashEvent(
        @NotNull UUID eventId,
        @NotBlank @Size(max = 20) String trackingNumber,
        @NotNull CashType type,
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal amount,
        @NotNull UUID agencyId,
        @NotNull UUID agentId,
        @NotBlank @Size(max = 201) String agentName,
        @NotNull Instant occurredAt
) {
}
