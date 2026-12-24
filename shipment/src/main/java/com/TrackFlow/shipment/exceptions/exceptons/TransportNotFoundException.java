package com.TrackFlow.shipment.exceptions.exceptons;

import java.util.UUID;

public class TransportNotFoundException extends RuntimeException {
    public TransportNotFoundException(UUID id) {
        super("Transport not found: " + id);
    }
}
