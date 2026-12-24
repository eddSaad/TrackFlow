package com.TrackFlow.shipment.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.Instant;
import java.util.UUID;

/** When and by whom a returned or canceled parcel was given back to its sender. */
@Embeddable
public record GivenBack(
        @Column(name = "given_back_at") Instant at,
        @Column(name = "given_back_by_id") UUID byId,
        @Column(name = "given_back_by_name", length = 201) String byName
) {
}
