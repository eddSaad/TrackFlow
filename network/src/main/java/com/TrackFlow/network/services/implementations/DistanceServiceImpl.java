package com.TrackFlow.network.services.implementations;

import com.TrackFlow.network.dtos.response.DistanceResponse;
import com.TrackFlow.network.entities.City;
import com.TrackFlow.network.exceptions.ResourceNotFoundException;
import com.TrackFlow.network.repositories.CityRepository;
import com.TrackFlow.network.services.interfaces.DistanceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class DistanceServiceImpl implements DistanceService {

    private static final double EARTH_RADIUS_KM = 6371;
    /** Roads are longer than the straight line between two cities. */
    private static final double ROAD_FACTOR = 1.3;

    private final CityRepository cityRepository;

    @Override
    @Transactional(readOnly = true)
    public DistanceResponse getDistance(String fromCityCode, String toCityCode) {
        City from = findCity(fromCityCode);
        City to = findCity(toCityCode);
        long km = Math.round(straightLineKm(from, to) * ROAD_FACTOR);
        log.debug("Distance from {} to {}: {} km", from.getCode(), to.getCode(), km);
        return new DistanceResponse(from.getCode(), to.getCode(), km);
    }

    /** Haversine formula. */
    private double straightLineKm(City from, City to) {
        double fromLatitude = Math.toRadians(from.getLatitude());
        double toLatitude = Math.toRadians(to.getLatitude());
        double halfLatitudeSin = Math.sin((toLatitude - fromLatitude) / 2);
        double halfLongitudeSin = Math.sin(Math.toRadians(to.getLongitude() - from.getLongitude()) / 2);
        double a = halfLatitudeSin * halfLatitudeSin
                + Math.cos(fromLatitude) * Math.cos(toLatitude) * halfLongitudeSin * halfLongitudeSin;
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(a));
    }

    private City findCity(String code) {
        return cityRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("City not found: " + code));
    }
}
