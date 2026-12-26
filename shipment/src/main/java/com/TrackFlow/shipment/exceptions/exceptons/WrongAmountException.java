package com.TrackFlow.shipment.exceptions.exceptons;

import lombok.Getter;

import java.math.BigDecimal;

/** The amount of the request is not the real one: nothing is changed. */
@Getter
public class WrongAmountException extends RuntimeException {

    private final BigDecimal expectedAmount;

    public WrongAmountException(BigDecimal expectedAmount) {
        super("The right amount is " + expectedAmount.toPlainString() + " MAD");
        this.expectedAmount = expectedAmount;
    }

    public static void throwIfDifferent(BigDecimal amount, BigDecimal expectedAmount) {
        if (amount.compareTo(expectedAmount) != 0) {
            throw new WrongAmountException(expectedAmount);
        }
    }
}
