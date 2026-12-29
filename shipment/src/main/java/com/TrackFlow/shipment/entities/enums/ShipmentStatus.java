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
            DELIVERY_FAILED, Set.of(AT_DESTINATION_WAREHOUSE, RETURNING),
            READY_TO_COLLECT, Set.of(DELIVERED, RETURNING),
            RETURNING, Set.of(RETURNED)
    );

    public boolean canTransitionTo(ShipmentStatus next) {
        return ALLOWED.getOrDefault(this, Set.of()).contains(next);
    }

    /** Status of a parcel that leaves on a trip, the same one when only its location changes. */
    public ShipmentStatus onTrip() {
        return this == AT_ORIGIN_WAREHOUSE ? IN_TRANSIT : this;
    }

    /** Status of a parcel that arrives at a warehouse, the same one when only its location changes. */
    public ShipmentStatus atWarehouse() {
        return switch (this) {
            case CREATED, RECEIVED_AT_AGENCY -> AT_ORIGIN_WAREHOUSE;
            case IN_TRANSIT, DELIVERY_FAILED -> AT_DESTINATION_WAREHOUSE;
            default -> this;
        };
    }

    /** Status of a parcel that a round brings to an agency, the same one when only its location changes. */
    public ShipmentStatus atTargetAgency() {
        return switch (this) {
            case AT_ORIGIN_WAREHOUSE, AT_DESTINATION_WAREHOUSE -> READY_TO_COLLECT;
            case RETURNING -> RETURNED;
            default -> this;
        };
    }
}
