package com.TrackFlow.payment.entities.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** The type gives the direction of the cash, because an amount is always positive. */
@Getter
@RequiredArgsConstructor
public enum CashType {
    SHIPMENT_PAID(true),
    REFUND(false),
    RETURN_FEE(true),
    /** Brought to the warehouse by a driver: never in the cash box of an agency. */
    COLLECTED_AT_HOME(true);

    /** True when the cash is received, false when it is given back. */
    private final boolean received;
}
