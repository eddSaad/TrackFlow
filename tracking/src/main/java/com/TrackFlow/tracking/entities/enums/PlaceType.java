package com.TrackFlow.tracking.entities.enums;

/** For ROAD, the city of the event is the destination of the trip. */
public enum PlaceType {
    AGENCY,
    WAREHOUSE,
    ROAD,
    /** At the address of the sender for CREATED, of the recipient for the other statuses. */
    HOME
}
