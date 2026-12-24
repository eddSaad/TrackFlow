package com.TrackFlow.shipment.exceptions.exceptons;

public class ShipmentNotFoundException extends RuntimeException {
    public ShipmentNotFoundException(String trackingNumber) {
        super("Shipment not found with tracking number: " + trackingNumber);
    }
}
