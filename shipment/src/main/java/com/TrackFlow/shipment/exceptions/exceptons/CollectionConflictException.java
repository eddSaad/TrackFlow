package com.TrackFlow.shipment.exceptions.exceptons;

import lombok.Getter;

import java.util.List;
import java.util.UUID;

/** Some collection requests are refused: nothing is changed. */
@Getter
public class CollectionConflictException extends RuntimeException {

    private final List<UUID> collectionIds;

    public CollectionConflictException(String message, List<UUID> collectionIds) {
        super(message);
        this.collectionIds = collectionIds;
    }
}
