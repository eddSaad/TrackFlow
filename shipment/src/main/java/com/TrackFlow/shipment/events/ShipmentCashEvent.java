package com.TrackFlow.shipment.events;

import com.TrackFlow.shipment.entities.enums.CashType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ShipmentCashEvent(
        UUID eventId,
        String trackingNumber,
        CashType type,
        BigDecimal amount,
        UUID agencyId,
        UUID agentId,
        String agentName,
        Instant occurredAt
) {
}
