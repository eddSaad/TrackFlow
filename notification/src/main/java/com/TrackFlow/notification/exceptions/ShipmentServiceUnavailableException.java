package com.TrackFlow.notification.exceptions;

/** Shipment, or the network service behind it. Can work later. */
public class ShipmentServiceUnavailableException extends RuntimeException {
    public ShipmentServiceUnavailableException() {
        super("Shipment service unavailable");
    }
}
