package com.TrackFlow.shipment.exceptions.exceptons;

import java.util.UUID;

public class CollectionNotFoundException extends RuntimeException {
    public CollectionNotFoundException(UUID id) {
        super("Collection request not found: " + id);
    }
}
