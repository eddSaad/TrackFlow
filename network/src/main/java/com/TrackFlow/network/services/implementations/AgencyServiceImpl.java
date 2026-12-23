package com.TrackFlow.network.services.implementations;

import com.TrackFlow.network.dtos.requests.CreateAgencyRequest;
import com.TrackFlow.network.dtos.requests.UpdateAgencyRequest;
import com.TrackFlow.network.dtos.response.AgencyResponse;
import com.TrackFlow.network.entities.Agency;
import com.TrackFlow.network.entities.City;
import com.TrackFlow.network.exceptions.DuplicateResourceException;
import com.TrackFlow.network.exceptions.ResourceNotFoundException;
import com.TrackFlow.network.repositories.AgencyRepository;
import com.TrackFlow.network.repositories.CityRepository;
import com.TrackFlow.network.services.interfaces.AgencyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class AgencyServiceImpl implements AgencyService {

    private final AgencyRepository agencyRepository;
    private final CityRepository cityRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AgencyResponse> getActiveAgencies(String cityCode) {
        return findAgencies(cityCode, true);
    }

    @Override
    @Transactional(readOnly = true)
    public AgencyResponse getAgency(UUID id) {
        return AgencyResponse.from(findAgency(id));
    }

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public List<AgencyResponse> searchAgencies(String cityCode, Boolean active) {
        return findAgencies(cityCode, active);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public AgencyResponse createAgency(CreateAgencyRequest request) {
        City city = cityRepository.findByCode(request.cityCode())
                .orElseThrow(() -> unknownCity(request.cityCode()));
        if (agencyRepository.existsByCode(request.code())) {
            throw new DuplicateResourceException("Agency code already exists: " + request.code());
        }
        if (agencyRepository.existsByCityCodeAndNameIgnoreCase(city.getCode(), request.name())) {
            throw duplicateName(city);
        }

        Agency agency = agencyRepository.save(
                new Agency(request.code(), request.name(), city, request.address(), request.phone()));
        log.info("Agency created: {}", agency.getCode());
        return AgencyResponse.from(agency);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public AgencyResponse updateAgency(UUID id, UpdateAgencyRequest request) {
        Agency agency = findAgency(id);
        City city = agency.getCity();
        if (agencyRepository.existsByCityCodeAndNameIgnoreCaseAndIdNot(city.getCode(), request.name(), id)) {
            throw duplicateName(city);
        }

        agency.setName(request.name());
        agency.setAddress(request.address());
        agency.setPhone(request.phone());
        log.info("Agency updated: {}", agency.getCode());
        return AgencyResponse.from(agency);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public AgencyResponse setActive(UUID id, boolean active) {
        Agency agency = findAgency(id);
        agency.setActive(active);
        log.info("Agency {} active: {}", agency.getCode(), active);
        return AgencyResponse.from(agency);
    }

    private List<AgencyResponse> findAgencies(String cityCode, Boolean active) {
        List<Specification<Agency>> filters = new ArrayList<>();
        if (cityCode != null) {
            if (!cityRepository.existsByCode(cityCode)) {
                throw unknownCity(cityCode);
            }
            filters.add((agency, query, builder) -> builder.equal(agency.get("city").get("code"), cityCode));
        }
        if (active != null) {
            filters.add((agency, query, builder) -> builder.equal(agency.get("active"), active));
        }
        return agencyRepository.findAll(Specification.allOf(filters), Sort.by("code")).stream()
                .map(AgencyResponse::from)
                .toList();
    }

    private Agency findAgency(UUID id) {
        return agencyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Agency not found: " + id));
    }

    private ResourceNotFoundException unknownCity(String code) {
        return new ResourceNotFoundException("City not found: " + code);
    }

    private DuplicateResourceException duplicateName(City city) {
        return new DuplicateResourceException("Agency name already exists in city: " + city.getCode());
    }
}
