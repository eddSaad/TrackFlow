package com.TrackFlow.shipment.services.implementations;

import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.exceptions.exceptons.InvalidShipmentException;

/** The street address of the recipient is only for a home delivery. */
public final class DeliveryAddressCheck {

    private DeliveryAddressCheck() {
    }

    public static void check(DeliveryMode mode, String streetAddress) {
        boolean home = mode == DeliveryMode.HOME;
        if (home && streetAddress == null) {
            throw new InvalidShipmentException("streetAddress is required when the delivery mode is HOME");
        }
        if (!home && streetAddress != null) {
            throw new InvalidShipmentException("streetAddress is not allowed when the delivery mode is AGENCY");
        }
    }
}
