package com.TrackFlow.identity.exceptions.exceptions;

public class EmailRequiredException extends RuntimeException {
    public EmailRequiredException() {
        super("Email is required");
    }
}