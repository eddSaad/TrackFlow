package com.TrackFlow.shipment.exceptions.exceptons;

import lombok.Getter;

import java.util.List;

/** Some parcels of a request are refused: nothing is changed. */
@Getter
public class ParcelConflictException extends RuntimeException {

    private final List<String> trackingNumbers;

    /** @param problem what is wrong with these parcels, for the beginning of the message */
    public ParcelConflictException(String problem, List<String> trackingNumbers) {
        super(problem + ": " + String.join(", ", trackingNumbers));
        this.trackingNumbers = trackingNumbers;
    }
}
