package com.TrackFlow.network.dtos.response;

import com.TrackFlow.network.entities.Region;

public record RegionResponse(String code, String nameFr, String nameAr) {

    public static RegionResponse from(Region region) {
        return new RegionResponse(region.getCode(), region.getNameFr(), region.getNameAr());
    }
}
