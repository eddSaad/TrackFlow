package com.TrackFlow.identity.dtos.request;

import com.TrackFlow.identity.entities.enums.Role;

import java.util.UUID;

/** Filters of the staff list: a null value filters nothing. */
public record StaffFilter(Role role, UUID agencyId, String cityCode, Boolean active) {}
