package com.TrackFlow.shipment.entities.enums;

public enum CollectionState {
    /** With or without a driver. */
    PLANNED,
    /** A visit was missed: the agent must call the sender for a new day. */
    TO_CALL_AGAIN,
    COLLECTED,
    CLOSED
}
