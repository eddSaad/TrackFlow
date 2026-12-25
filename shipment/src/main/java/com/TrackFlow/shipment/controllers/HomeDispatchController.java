package com.TrackFlow.shipment.controllers;

import com.TrackFlow.shipment.dtos.requests.CorrectAddressRequest;
import com.TrackFlow.shipment.dtos.requests.DriverParcelsRequest;
import com.TrackFlow.shipment.dtos.response.HomeReturnsResponse;
import com.TrackFlow.shipment.dtos.response.HomesResponse;
import com.TrackFlow.shipment.homes.HomeDispatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Home deliveries", description = "Home deliveries of the city of the logged-in dispatcher")
@RestController
@RequestMapping("/v1/api/shipment/dispatch/homes")
@RequiredArgsConstructor
public class HomeDispatchController {

    private final HomeDispatchService homeDispatchService;

    @Operation(
            summary = "List the home deliveries",
            description = "To give to a driver, given but not taken yet, and out for delivery."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Home deliveries of the city")
    })
    @GetMapping
    public HomesResponse getHomes() {
        return homeDispatchService.findAll();
    }

    @Operation(
            summary = "Give parcels to a driver, or change their driver",
            description = "Possible until the driver takes the parcel. All or nothing: one refused parcel refuses "
                    + "the request."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Parcels given"),
            @ApiResponse(responseCode = "400", description = "Invalid request body, or not an active MOTORBIKE or VAN "
                    + "driver of the city", content = @Content),
            @ApiResponse(responseCode = "409", description = "Some parcels are not to give anymore, are too heavy for "
                    + "the driver or have an address to correct", content = @Content),
            @ApiResponse(responseCode = "503", description = "Identity service unavailable, nothing is saved",
                    content = @Content)
    })
    @PostMapping("/give")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void give(@Valid @RequestBody DriverParcelsRequest request) {
        homeDispatchService.give(request);
    }

    @Operation(summary = "Correct a wrong address", description = "The new address is in the same city.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Address corrected"),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content),
            @ApiResponse(responseCode = "403", description = "The recipient is in another city", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown shipment", content = @Content),
            @ApiResponse(responseCode = "409", description = "The address is not to correct", content = @Content)
    })
    @PutMapping("/{trackingNumber}/address")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void correctAddress(@PathVariable String trackingNumber, @Valid @RequestBody CorrectAddressRequest request) {
        homeDispatchService.correctAddress(trackingNumber, request.streetAddress());
    }

    @Operation(summary = "List the parcels that the drivers must bring back, per driver")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Parcels that were not delivered")
    })
    @GetMapping("/returns")
    public List<HomeReturnsResponse> getReturns() {
        return homeDispatchService.findReturns();
    }

    @Operation(
            summary = "Confirm parcels that a driver brings back",
            description = "All or nothing: one refused parcel refuses the request. The other parcels of the driver "
                    + "stay in the list."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Parcels at the warehouse"),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content),
            @ApiResponse(responseCode = "409", description = "Some parcels are not to bring back by this driver",
                    content = @Content)
    })
    @PostMapping("/returns")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmReturns(@Valid @RequestBody DriverParcelsRequest request) {
        homeDispatchService.confirmReturns(request);
    }
}
