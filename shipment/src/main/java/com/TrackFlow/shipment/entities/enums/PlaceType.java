package com.TrackFlow.shipment.entities.enums;

/** Where a status changed. */
public enum PlaceType {
    AGENCY, WAREHOUSE, ROAD,
    /** At the address of the sender for CREATED, of the recipient for the other statuses. */
    HOME
}
