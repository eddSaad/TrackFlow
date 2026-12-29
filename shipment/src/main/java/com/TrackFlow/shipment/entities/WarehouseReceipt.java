package com.TrackFlow.shipment.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.Instant;
import java.util.UUID;

/** When and by whom a parcel collected at home and its cash were confirmed at the warehouse. */
@Embeddable
public record WarehouseReceipt(
        @Column(name = "received_at") Instant at,
        @Column(name = "received_by_id") UUID byId,
        @Column(name = "received_by_name", length = 201) String byName
) {
}
