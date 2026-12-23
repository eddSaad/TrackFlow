package com.TrackFlow.network.services.interfaces;

import com.TrackFlow.network.dtos.response.DistanceResponse;

public interface DistanceService {
    DistanceResponse getDistance(String fromCityCode, String toCityCode);
}
