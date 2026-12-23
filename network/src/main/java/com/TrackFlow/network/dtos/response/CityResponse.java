package com.TrackFlow.network.dtos.response;

import com.TrackFlow.network.entities.City;

public record CityResponse(
        String code,
        String nameFr,
        String nameAr,
        String regionCode,
        double latitude,
        double longitude
) {

    public static CityResponse from(City city) {
        return new CityResponse(
                city.getCode(),
                city.getNameFr(),
                city.getNameAr(),
                city.getRegion().getCode(),
                city.getLatitude(),
                city.getLongitude()
        );
    }
}
