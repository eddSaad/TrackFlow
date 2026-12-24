package com.TrackFlow.shipment.entities.enums;

import java.util.Map;
import java.util.Set;

public enum ShipmentStatus {
    /** Collected at the home of the sender. */
    CREATED,
    RECEIVED_AT_AGENCY,
    AT_ORIGIN_WAREHOUSE,
    IN_TRANSIT,
    AT_DESTINATION_WAREHOUSE,
    OUT_FOR_DELIVERY,
    DELIVERY_FAILED,
    READY_TO_COLLECT,
    RETURNING,
    DELIVERED,
    RETURNED,
    CANCELED;

    /** A status without entry is final. */
    private static final Map<ShipmentStatus, Set<ShipmentStatus>> ALLOWED = Map.of(
            CREATED, Set.of(AT_ORIGIN_WAREHOUSE),
            RECEIVED_AT_AGENCY, Set.of(AT_ORIGIN_WAREHOUSE, CANCELED),
            AT_ORIGIN_WAREHOUSE, Set.of(IN_TRANSIT, OUT_FOR_DELIVERY, READY_TO_COLLECT, CANCELED),
            IN_TRANSIT, Set.of(AT_DESTINATION_WAREHOUSE),
            AT_DESTINATION_WAREHOUSE, Set.of(OUT_FOR_DELIVERY, READY_TO_COLLECT, RETURNING),
            OUT_FOR_DELIVERY, Set.of(DELIVERED, DELIVERY_FAILED),
            DELIVERY_FAILED, Set.of(AT_DESTINATION_WAREHOUSE),
            READY_TO_COLLECT, Set.of(DELIVERED, RETURNING),
            RETURNING, Set.of(RETURNED)
    );

    public boolean canTransitionTo(ShipmentStatus next) {
        return ALLOWED.getOrDefault(this, Set.of()).contains(next);
    }
}
