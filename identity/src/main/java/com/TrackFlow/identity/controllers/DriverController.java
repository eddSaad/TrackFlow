package com.TrackFlow.identity.controllers;

import com.TrackFlow.identity.dtos.response.DriverResponse;
import com.TrackFlow.identity.entities.enums.DriverType;
import com.TrackFlow.identity.services.DriverService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Drivers", description = "Drivers of a city, reserved for dispatchers")
@RestController
@RequestMapping("/v1/api/staff/drivers")
@RequiredArgsConstructor
public class DriverController {

    private final DriverService driverService;

    @Operation(summary = "List the active drivers of the city of the dispatcher")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Drivers, without contact data"),
            @ApiResponse(responseCode = "400", description = "Unknown type", content = @Content),
            @ApiResponse(responseCode = "403", description = "Caller is not a dispatcher", content = @Content)
    })
    @GetMapping
    public List<DriverResponse> findActiveDrivers(
            @RequestParam(required = false) DriverType type,
            @Parameter(hidden = true) Authentication authentication) {
        return driverService.findActiveDrivers((String) authentication.getCredentials(), type);
    }
}
