package com.TrackFlow.shipment.entities.enums;

import lombok.Getter;

import java.util.EnumSet;
import java.util.Set;

/** How a customer filters his shipments. */
@Getter
public enum ShipmentGroup {
    ALL(EnumSet.allOf(ShipmentStatus.class)),
    DELIVERED(EnumSet.of(ShipmentStatus.DELIVERED)),
    RETURNED_OR_CANCELED(EnumSet.of(ShipmentStatus.RETURNING, ShipmentStatus.RETURNED, ShipmentStatus.CANCELED)),
    /** All the others. */
    ON_THE_WAY(EnumSet.complementOf(EnumSet.of(ShipmentStatus.DELIVERED,
            ShipmentStatus.RETURNING, ShipmentStatus.RETURNED, ShipmentStatus.CANCELED)));

    private final Set<ShipmentStatus> statuses;

    ShipmentGroup(Set<ShipmentStatus> statuses) {
        this.statuses = Set.copyOf(statuses);
    }
}
