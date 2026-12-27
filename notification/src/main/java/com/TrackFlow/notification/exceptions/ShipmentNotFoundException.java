package com.TrackFlow.notification.exceptions;

public class ShipmentNotFoundException extends RuntimeException {
    public ShipmentNotFoundException(String trackingNumber) {
        super("Shipment not found: " + trackingNumber);
    }
}
