package com.TrackFlow.identity.exceptions.exceptions;

public class InvalidRegistrationSessionException extends RuntimeException {
    public InvalidRegistrationSessionException() {
        super("Registration session is invalid or expired");
    }
}