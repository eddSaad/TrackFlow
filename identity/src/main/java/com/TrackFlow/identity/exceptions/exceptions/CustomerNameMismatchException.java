package com.TrackFlow.identity.exceptions.exceptions;

public class CustomerNameMismatchException extends RuntimeException {
    public CustomerNameMismatchException() {
        super("This ID belongs to another name");
    }
}
