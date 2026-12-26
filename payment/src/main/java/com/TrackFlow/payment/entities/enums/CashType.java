package com.TrackFlow.payment.entities.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** The type gives the direction of the cash, because an amount is always positive. */
@Getter
@RequiredArgsConstructor
public enum CashType {
    SHIPMENT_PAID(true),
    REFUND(false),
    RETURN_FEE(true);

    /** True when the agency receives the cash, false when it gives the cash back. */
    private final boolean received;
}
