package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.security.Agent;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.Instant;
import java.util.UUID;

/** Where, by whom and when a status changed. */
@Embeddable
public record StatusChange(
        @Column(nullable = false, length = 100) String place,
        @Column(nullable = false, length = 10) String cityCode,
        @Column(nullable = false) UUID changedById,
        @Column(nullable = false, length = 201) String changedByName,
        @Column(nullable = false) Instant changedAt
) {

    public static StatusChange at(AgencySnapshot agency, Agent agent, Instant changedAt) {
        return new StatusChange(agency.agencyName(), agency.cityCode(), agent.id(), agent.name(), changedAt);
    }
}
