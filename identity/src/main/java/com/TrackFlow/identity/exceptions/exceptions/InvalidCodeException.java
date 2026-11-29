package com.TrackFlow.identity.exceptions.exceptions;

public class InvalidCodeException extends RuntimeException {
    public InvalidCodeException() {
        super("Invalid or expired code");
    }
}