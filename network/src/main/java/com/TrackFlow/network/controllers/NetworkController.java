package com.TrackFlow.network.controllers;

import com.TrackFlow.network.dtos.response.AgencyResponse;
import com.TrackFlow.network.dtos.response.CityResponse;
import com.TrackFlow.network.dtos.response.DistanceResponse;
import com.TrackFlow.network.dtos.response.RegionResponse;
import com.TrackFlow.network.services.interfaces.AgencyService;
import com.TrackFlow.network.services.interfaces.DistanceService;
import com.TrackFlow.network.services.interfaces.LocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Network", description = "Regions, cities, agencies and distances, for any logged-in user")
@RestController
@RequestMapping("/v1/api/network")
@RequiredArgsConstructor
public class NetworkController {

    private final LocationService locationService;
    private final AgencyService agencyService;
    private final DistanceService distanceService;

    @Operation(summary = "List the regions")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Regions")
    })
    @GetMapping("/regions")
    public List<RegionResponse> getRegions() {
        return locationService.getRegions();
    }

    @Operation(summary = "List the cities, of one region or of all, without login")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cities"),
            @ApiResponse(responseCode = "404", description = "Unknown region", content = @Content)
    })
    @GetMapping("/cities")
    public List<CityResponse> getCities(@RequestParam(required = false) String region) {
        return locationService.getCities(region);
    }

    @Operation(summary = "Get a city")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "City found"),
            @ApiResponse(responseCode = "404", description = "Unknown city", content = @Content)
    })
    @GetMapping("/cities/{code}")
    public CityResponse getCity(@PathVariable String code) {
        return locationService.getCity(code);
    }

    @Operation(summary = "List the active agencies of a city")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Active agencies"),
            @ApiResponse(responseCode = "400", description = "Missing city", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown city", content = @Content)
    })
    @GetMapping("/agencies")
    public List<AgencyResponse> getActiveAgencies(@RequestParam String city) {
        return agencyService.getActiveAgencies(city);
    }

    @Operation(summary = "Get an agency, even when it is inactive")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Agency found"),
            @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown agency", content = @Content)
    })
    @GetMapping("/agencies/{id}")
    public AgencyResponse getAgency(@PathVariable UUID id) {
        return agencyService.getAgency(id);
    }

    @Operation(summary = "Estimate the road distance between two cities")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Distance in km"),
            @ApiResponse(responseCode = "400", description = "Missing city", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown city", content = @Content)
    })
    @GetMapping("/distance")
    public DistanceResponse getDistance(@RequestParam String from, @RequestParam String to) {
        return distanceService.getDistance(from, to);
    }
}
