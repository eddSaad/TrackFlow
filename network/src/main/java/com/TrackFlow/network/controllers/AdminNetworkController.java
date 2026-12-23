package com.TrackFlow.network.controllers;

import com.TrackFlow.network.dtos.requests.CreateAgencyRequest;
import com.TrackFlow.network.dtos.requests.CreateCityRequest;
import com.TrackFlow.network.dtos.requests.UpdateAgencyActiveRequest;
import com.TrackFlow.network.dtos.requests.UpdateAgencyRequest;
import com.TrackFlow.network.dtos.response.AgencyResponse;
import com.TrackFlow.network.dtos.response.CityResponse;
import com.TrackFlow.network.services.interfaces.AgencyService;
import com.TrackFlow.network.services.interfaces.LocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Network administration", description = "Agency and city management reserved for admins")
@RestController
@RequestMapping("/v1/api/network/admin")
@RequiredArgsConstructor
public class AdminNetworkController {

    private final AgencyService agencyService;
    private final LocationService locationService;

    @Operation(summary = "List all agencies, filtered by city and active state")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Agencies"),
            @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content),
            @ApiResponse(responseCode = "403", description = "Caller is not an admin", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown city", content = @Content)
    })
    @GetMapping("/agencies")
    public List<AgencyResponse> searchAgencies(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Boolean active) {
        return agencyService.searchAgencies(city, active);
    }

    @Operation(summary = "Create an agency")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Agency created"),
            @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content),
            @ApiResponse(responseCode = "403", description = "Caller is not an admin", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown city", content = @Content),
            @ApiResponse(responseCode = "409", description = "Code already used, or name already used in this city", content = @Content)
    })
    @PostMapping("/agencies")
    @ResponseStatus(HttpStatus.CREATED)
    public AgencyResponse createAgency(@Valid @RequestBody CreateAgencyRequest request) {
        return agencyService.createAgency(request);
    }

    @Operation(summary = "Change the name, address and phone of an agency")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Agency updated"),
            @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content),
            @ApiResponse(responseCode = "403", description = "Caller is not an admin", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown agency", content = @Content),
            @ApiResponse(responseCode = "409", description = "Name already used in this city", content = @Content)
    })
    @PutMapping("/agencies/{id}")
    public AgencyResponse updateAgency(@PathVariable UUID id, @Valid @RequestBody UpdateAgencyRequest request) {
        return agencyService.updateAgency(id, request);
    }

    @Operation(summary = "Activate or deactivate an agency")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Agency updated"),
            @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content),
            @ApiResponse(responseCode = "403", description = "Caller is not an admin", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown agency", content = @Content)
    })
    @PatchMapping("/agencies/{id}/active")
    public AgencyResponse setActive(@PathVariable UUID id, @Valid @RequestBody UpdateAgencyActiveRequest request) {
        return agencyService.setActive(id, request.active());
    }

    @Operation(summary = "Add a city and its warehouse")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "City created"),
            @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content),
            @ApiResponse(responseCode = "403", description = "Caller is not an admin", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown region", content = @Content),
            @ApiResponse(responseCode = "409", description = "Code already used", content = @Content)
    })
    @PostMapping("/cities")
    @ResponseStatus(HttpStatus.CREATED)
    public CityResponse createCity(@Valid @RequestBody CreateCityRequest request) {
        return locationService.createCity(request);
    }
}
