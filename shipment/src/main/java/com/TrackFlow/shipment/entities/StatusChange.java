package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.entities.enums.FailureReason;
import com.TrackFlow.shipment.entities.enums.PlaceType;
import com.TrackFlow.shipment.security.Employee;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.Instant;
import java.util.UUID;

/**
 * Where, by whom and when a status changed. The place is the name of the agency, null for the other types.
 * The failure reason is only for DELIVERY_FAILED.
 */
@Embeddable
public record StatusChange(
        @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) PlaceType placeType,
        @Column(length = 100) String place,
        @Column(nullable = false, length = 10) String cityCode,
        @Column(nullable = false) UUID changedById,
        @Column(nullable = false, length = 201) String changedByName,
        @Column(nullable = false) Instant changedAt,
        @Enumerated(EnumType.STRING) @Column(length = 20) FailureReason failureReason
) {

    public static StatusChange atAgency(AgencySnapshot agency, Employee employee, Instant changedAt) {
        return new StatusChange(PlaceType.AGENCY, agency.agencyName(), agency.cityCode(),
                employee.id(), employee.name(), changedAt, null);
    }

    public static StatusChange atWarehouse(String cityCode, Employee employee, Instant changedAt) {
        return new StatusChange(PlaceType.WAREHOUSE, null, cityCode,
                employee.id(), employee.name(), changedAt, null);
    }

    public static StatusChange onRoad(String destinationCityCode, Employee employee, Instant changedAt) {
        return new StatusChange(PlaceType.ROAD, null, destinationCityCode,
                employee.id(), employee.name(), changedAt, null);
    }

    /** The failure reason is null when the parcel is delivered, or collected from its sender. */
    public static StatusChange atHome(String cityCode, Employee employee, Instant changedAt,
                                      FailureReason failureReason) {
        return new StatusChange(PlaceType.HOME, null, cityCode,
                employee.id(), employee.name(), changedAt, failureReason);
    }
}
