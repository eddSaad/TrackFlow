package com.TrackFlow.shipment.entities;

import jakarta.persistence.Embeddable;

import java.util.UUID;

/** Copy of an agency at the creation, so that reading a shipment does not need the network service. */
@Embeddable
public record AgencySnapshot(UUID agencyId, String agencyName, String cityCode) {
}
