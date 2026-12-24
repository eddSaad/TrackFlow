package com.TrackFlow.tracking.entities.enums;

public enum ShipmentStatus {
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
    CANCELED
}
