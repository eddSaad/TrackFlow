package com.TrackFlow.shipment.dtos.exceptions;

import java.time.Instant;
import java.util.List;

public record ParcelConflictDTO(
        Instant date,
        String message,
        List<String> trackingNumbers
) {
}
