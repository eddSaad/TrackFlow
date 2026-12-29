package com.TrackFlow.shipment.dtos.exceptions;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CollectionConflictDTO(
        Instant date,
        String message,
        List<UUID> collectionIds
) {
}
