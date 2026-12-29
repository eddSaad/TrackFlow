package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.AgencySnapshot;
import com.TrackFlow.shipment.entities.Shipment;

/** The agency where the parcel must finally arrive: its origin agency when it goes back to the sender. */
public record TargetAgencyResponse(String agencyName, String cityCode) {

    public static TargetAgencyResponse of(Shipment shipment) {
        return of(shipment.target());
    }

    public static TargetAgencyResponse of(AgencySnapshot agency) {
        return new TargetAgencyResponse(agency.agencyName(), agency.cityCode());
    }
}
