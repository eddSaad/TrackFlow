package com.TrackFlow.shipment.transport;

import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.exceptions.exceptons.ParcelConflictException;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** A request with several parcels is all or nothing. */
public final class ParcelCheck {

    private ParcelCheck() {
    }

    /** Refuses the whole request when one requested parcel is not in the parcels that can be moved. */
    public static void allFound(Set<String> requested, Stream<Shipment> movable) {
        Set<String> found = movable.map(Shipment::getTrackingNumber).collect(Collectors.toSet());
        List<String> refused = requested.stream().filter(number -> !found.contains(number)).sorted().toList();
        if (!refused.isEmpty()) {
            throw new ParcelConflictException("These parcels are not in the right place anymore", refused);
        }
    }

    /** Refuses the whole request when one of its parcels has this problem. */
    public static void noneMatch(List<Shipment> parcels, Predicate<Shipment> refusedWhen, String problem) {
        List<String> refused = parcels.stream().filter(refusedWhen).map(Shipment::getTrackingNumber).toList();
        if (!refused.isEmpty()) {
            throw new ParcelConflictException(problem, refused);
        }
    }
}
