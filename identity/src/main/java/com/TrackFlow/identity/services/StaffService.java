package com.TrackFlow.identity.services;

import com.TrackFlow.identity.dtos.request.CreateStaffRequest;
import com.TrackFlow.identity.dtos.request.StaffFilter;
import com.TrackFlow.identity.dtos.request.UpdateStaffRequest;
import com.TrackFlow.identity.dtos.response.PageResponse;
import com.TrackFlow.identity.dtos.response.StaffResponse;

import java.util.UUID;

public interface StaffService {

    PageResponse<StaffResponse> search(StaffFilter filter, int page, int size);

    StaffResponse get(UUID id);

    StaffResponse create(CreateStaffRequest request);

    StaffResponse update(UUID id, UpdateStaffRequest request);

    StaffResponse setActive(UUID id, boolean active, UUID adminId);

    void sendInvitation(UUID id);
}
