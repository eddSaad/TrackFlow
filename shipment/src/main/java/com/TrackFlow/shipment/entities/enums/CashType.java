package com.TrackFlow.shipment.entities.enums;

/** Why cash is received from the sender, or given back to him. */
public enum CashType {
    SHIPMENT_PAID, REFUND, RETURN_FEE,
    /** Paid to the driver at the home of the sender, never at an agency. */
    COLLECTED_AT_HOME
}
