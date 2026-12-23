package com.TrackFlow.identity.exceptions.exceptions;

public class StaffNotFoundException extends RuntimeException {
    public StaffNotFoundException() {
        super("Staff member not found");
    }
}
