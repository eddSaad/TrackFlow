package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.entities.enums.LocationType;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.util.UUID;

/** Where a parcel is now. The agency is only for the AGENCY type. */
@Embeddable
public record Location(
        @Enumerated(EnumType.STRING)
        @Column(name = "location_type", nullable = false, length = 10) LocationType type,
        @Column(name = "location_city_code", nullable = false, length = 10) String cityCode,
        @Column(name = "location_agency_id") UUID agencyId
) {

    public static Location atAgency(AgencySnapshot agency) {
        return new Location(LocationType.AGENCY, agency.cityCode(), agency.agencyId());
    }

    public static Location atWarehouse(String cityCode) {
        return new Location(LocationType.WAREHOUSE, cityCode, null);
    }

    public static Location onRoad(String cityCode) {
        return new Location(LocationType.ON_ROAD, cityCode, null);
    }

    public static Location atHome(String cityCode) {
        return new Location(LocationType.HOME, cityCode, null);
    }

    public boolean isAgency(UUID id) {
        return type == LocationType.AGENCY && agencyId.equals(id);
    }

    public boolean isWarehouseOf(String city) {
        return type == LocationType.WAREHOUSE && cityCode.equals(city);
    }
}
