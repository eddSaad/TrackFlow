package com.TrackFlow.shipment.dtos.exceptions;

import java.math.BigDecimal;
import java.time.Instant;

public record WrongAmountDTO(
        Instant date,
        String message,
        BigDecimal expectedAmount
) {
}
