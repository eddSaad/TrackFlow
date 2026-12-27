package com.TrackFlow.shipment.exceptions.exceptons;

public class ShipmentNotFoundException extends RuntimeException {
    /** The same message for an unknown number and for a wrong format. */
    public ShipmentNotFoundException() {
        super("Shipment not found");
    }

    public ShipmentNotFoundException(String trackingNumber) {
        super("Shipment not found with tracking number: " + trackingNumber);
    }
}
