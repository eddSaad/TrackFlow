package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.entities.enums.PlaceType;
import com.TrackFlow.shipment.security.Employee;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.Instant;
import java.util.UUID;

/** Where, by whom and when a status changed. The place is the name of the agency, null for the other types. */
@Embeddable
public record StatusChange(
        @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) PlaceType placeType,
        @Column(length = 100) String place,
        @Column(nullable = false, length = 10) String cityCode,
        @Column(nullable = false) UUID changedById,
        @Column(nullable = false, length = 201) String changedByName,
        @Column(nullable = false) Instant changedAt
) {

    public static StatusChange atAgency(AgencySnapshot agency, Employee employee, Instant changedAt) {
        return new StatusChange(PlaceType.AGENCY, agency.agencyName(), agency.cityCode(),
                employee.id(), employee.name(), changedAt);
    }

    public static StatusChange atWarehouse(String cityCode, Employee employee, Instant changedAt) {
        return new StatusChange(PlaceType.WAREHOUSE, null, cityCode, employee.id(), employee.name(), changedAt);
    }

    public static StatusChange onRoad(String destinationCityCode, Employee employee, Instant changedAt) {
        return new StatusChange(PlaceType.ROAD, null, destinationCityCode, employee.id(), employee.name(), changedAt);
    }
}
