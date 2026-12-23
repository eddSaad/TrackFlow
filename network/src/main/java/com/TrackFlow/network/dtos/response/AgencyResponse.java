package com.TrackFlow.network.dtos.response;

import com.TrackFlow.network.entities.Agency;

import java.util.UUID;

public record AgencyResponse(
        UUID id,
        String code,
        String name,
        String cityCode,
        String address,
        String phone,
        boolean active
) {

    public static AgencyResponse from(Agency agency) {
        return new AgencyResponse(
                agency.getId(),
                agency.getCode(),
                agency.getName(),
                agency.getCity().getCode(),
                agency.getAddress(),
                agency.getPhone(),
                agency.isActive()
        );
    }
}
