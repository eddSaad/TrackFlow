package com.TrackFlow.shipment.exceptions.exceptons;

import lombok.Getter;

import java.util.List;

/** Some parcels of a request are not in the right place anymore: nothing is changed. */
@Getter
public class ParcelConflictException extends RuntimeException {

    private final List<String> trackingNumbers;

    public ParcelConflictException(List<String> trackingNumbers) {
        super("These parcels are not in the right place anymore: " + String.join(", ", trackingNumbers));
        this.trackingNumbers = trackingNumbers;
    }
}
