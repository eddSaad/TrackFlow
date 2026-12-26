package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.entities.enums.CashType;

import java.math.BigDecimal;

/** An amount in MAD, always positive: the type tells who pays. */
public record CashAmount(CashType type, BigDecimal amount) {

    public CashAmount {
        amount = amount.setScale(Price.DECIMALS);
    }
}
