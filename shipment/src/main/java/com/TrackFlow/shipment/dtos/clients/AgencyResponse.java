package com.TrackFlow.shipment.dtos.clients;

import com.TrackFlow.shipment.entities.AgencySnapshot;

import java.util.UUID;

public record AgencyResponse(UUID id, String name, String cityCode, String address, String phone, boolean active) {

    public AgencySnapshot toSnapshot() {
        return new AgencySnapshot(id, name, cityCode);
    }
}
