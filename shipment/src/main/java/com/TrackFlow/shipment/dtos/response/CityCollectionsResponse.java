package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.CollectionRequest;
import com.TrackFlow.shipment.entities.enums.HalfDay;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** The collections of a city: visits without driver, visits with a driver, and parcels that the drivers bring. */
public record CityCollectionsResponse(List<Visit> toGive, List<Visit> withDriver, List<DriverParcels> toReceive) {

    /** Without the ID number. The driver is null in toGive. Late when the half-day is over. */
    public record Visit(
            UUID id,
            LocalDate visitDay,
            HalfDay halfDay,
            boolean late,
            PersonResponse sender,
            String collectionAddress,
            String agencyName,
            boolean moreThan20Kg,
            int missedVisits,
            DriverResponse driver
    ) {

        public static Visit from(CollectionRequest request, boolean late) {
            return new Visit(request.getId(), request.getVisitDay(), request.getHalfDay(), late,
                    PersonResponse.senderOf(request), request.getCollectionAddress(),
                    request.getOrigin().agencyName(), request.isMoreThan20Kg(), request.getMissedVisits(),
                    request.getDriver() == null ? null : DriverResponse.of(request.getDriver()));
        }
    }

    public record DriverParcels(DriverResponse driver, List<CollectedParcelResponse> parcels, BigDecimal totalCash) {

        /** All the requests are of the same driver. */
        public static DriverParcels from(List<CollectionRequest> collected) {
            return new DriverParcels(
                    DriverResponse.of(collected.getFirst().getDriver()),
                    collected.stream().map(CollectedParcelResponse::from).toList(),
                    CollectionRequest.totalCash(collected));
        }
    }
}
