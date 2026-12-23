package com.TrackFlow.network.services.interfaces;

import com.TrackFlow.network.dtos.requests.CreateAgencyRequest;
import com.TrackFlow.network.dtos.requests.UpdateAgencyRequest;
import com.TrackFlow.network.dtos.response.AgencyResponse;

import java.util.List;
import java.util.UUID;

public interface AgencyService {
    List<AgencyResponse> getActiveAgencies(String cityCode);
    AgencyResponse getAgency(UUID id);
    List<AgencyResponse> searchAgencies(String cityCode, Boolean active);
    AgencyResponse createAgency(CreateAgencyRequest request);
    AgencyResponse updateAgency(UUID id, UpdateAgencyRequest request);
    AgencyResponse setActive(UUID id, boolean active);
}
