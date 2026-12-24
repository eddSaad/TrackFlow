package com.TrackFlow.shipment.dtos.response;

import java.util.List;
import java.util.UUID;

/** What a round brings to an agency and picks up there. */
public record AgencyStopResponse(
        UUID agencyId,
        String agencyName,
        List<ParcelResponse> toBring,
        List<ParcelResponse> toPickUp
) {
}
