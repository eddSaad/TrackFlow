package com.TrackFlow.shipment.entities.enums;

/** Why a parcel goes back to its sender. */
public enum ReturnReason {
    REFUSED,
    /** The recipient did not come to the agency before the last day. */
    NOT_COLLECTED
}
