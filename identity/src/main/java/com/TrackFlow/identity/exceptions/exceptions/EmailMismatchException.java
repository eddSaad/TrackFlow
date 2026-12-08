package com.TrackFlow.identity.exceptions.exceptions;

public class EmailMismatchException extends RuntimeException {

    public EmailMismatchException() {
        super("Email does not match our records");
    }
}