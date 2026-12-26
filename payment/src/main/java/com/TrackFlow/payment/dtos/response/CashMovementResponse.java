package com.TrackFlow.payment.dtos.response;

import com.TrackFlow.payment.entities.CashMovement;
import com.TrackFlow.payment.entities.enums.CashType;

import java.math.BigDecimal;
import java.time.Instant;

public record CashMovementResponse(
        Instant occurredAt,
        String trackingNumber,
        CashType type,
        String agentName,
        BigDecimal amount
) {

    // Oracle does not keep the zeros at the end of an amount
    public CashMovementResponse {
        amount = amount.setScale(2);
    }

    public static CashMovementResponse from(CashMovement movement) {
        return new CashMovementResponse(movement.getOccurredAt(), movement.getTrackingNumber(), movement.getType(),
                movement.getAgentName(), movement.getAmount());
    }
}
