package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.entities.enums.DriverType;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.util.UUID;

/** A driver checked in the identity service. */
@Embeddable
public record Driver(
        @Column(name = "driver_id") UUID id,
        @Column(name = "driver_name", length = 201) String name,
        @Enumerated(EnumType.STRING) @Column(name = "driver_type", length = 10) DriverType type
) {
}
