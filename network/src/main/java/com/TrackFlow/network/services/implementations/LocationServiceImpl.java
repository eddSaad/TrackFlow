package com.TrackFlow.network.services.implementations;

import com.TrackFlow.network.dtos.requests.CreateCityRequest;
import com.TrackFlow.network.dtos.response.CityResponse;
import com.TrackFlow.network.dtos.response.RegionResponse;
import com.TrackFlow.network.entities.City;
import com.TrackFlow.network.entities.Region;
import com.TrackFlow.network.exceptions.DuplicateResourceException;
import com.TrackFlow.network.exceptions.ResourceNotFoundException;
import com.TrackFlow.network.repositories.CityRepository;
import com.TrackFlow.network.repositories.RegionRepository;
import com.TrackFlow.network.services.interfaces.LocationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class LocationServiceImpl implements LocationService {

    private final RegionRepository regionRepository;
    private final CityRepository cityRepository;
    private final CityCreator cityCreator;

    @Override
    @Transactional(readOnly = true)
    public List<RegionResponse> getRegions() {
        return regionRepository.findAllByOrderByCode().stream().map(RegionResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CityResponse> getCities(String regionCode) {
        return findCities(regionCode).stream().map(CityResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CityResponse getCity(String code) {
        return cityRepository.findByCode(code)
                .map(CityResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("City not found: " + code));
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public CityResponse createCity(CreateCityRequest request) {
        Region region = regionRepository.findByCode(request.regionCode())
                .orElseThrow(() -> unknownRegion(request.regionCode()));
        if (cityRepository.existsByCode(request.code())) {
            throw new DuplicateResourceException("City code already exists: " + request.code());
        }

        City city = cityCreator.create(new City(
                request.code(),
                request.nameFr(),
                request.nameAr(),
                region,
                request.latitude(),
                request.longitude()
        ));
        log.info("City added with its warehouse: {}", city.getCode());
        return CityResponse.from(city);
    }

    private List<City> findCities(String regionCode) {
        if (regionCode == null) {
            return cityRepository.findAllByOrderByNameFr();
        }
        if (!regionRepository.existsByCode(regionCode)) {
            throw unknownRegion(regionCode);
        }
        return cityRepository.findByRegionCodeOrderByNameFr(regionCode);
    }

    private ResourceNotFoundException unknownRegion(String code) {
        return new ResourceNotFoundException("Region not found: " + code);
    }
}
