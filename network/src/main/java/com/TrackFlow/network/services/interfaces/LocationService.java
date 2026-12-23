package com.TrackFlow.network.services.interfaces;

import com.TrackFlow.network.dtos.requests.CreateCityRequest;
import com.TrackFlow.network.dtos.response.CityResponse;
import com.TrackFlow.network.dtos.response.RegionResponse;

import java.util.List;

public interface LocationService {
    List<RegionResponse> getRegions();
    List<CityResponse> getCities(String regionCode);

    CityResponse getCity(String code);
    CityResponse createCity(CreateCityRequest request);
}
