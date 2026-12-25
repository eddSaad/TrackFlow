package com.TrackFlow.shipment.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.Instant;
import java.util.UUID;

/** When and by whom a wrong address was corrected. */
@Embeddable
public record AddressCorrection(
        @Column(name = "address_corrected_at") Instant at,
        @Column(name = "address_corrected_by_id") UUID byId,
        @Column(name = "address_corrected_by_name", length = 201) String byName
) {
}
