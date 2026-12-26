package com.TrackFlow.payment.exceptions;

/** An event that can never be saved, so it is useless to try again. */
public class InvalidEventException extends RuntimeException {
    public InvalidEventException(String message) {
        super(message);
    }
}
