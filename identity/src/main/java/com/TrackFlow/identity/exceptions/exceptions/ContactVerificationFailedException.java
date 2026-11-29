package com.TrackFlow.identity.exceptions.exceptions;

public class ContactVerificationFailedException extends RuntimeException {
    public ContactVerificationFailedException() {
        super("Verification failed");
    }
}