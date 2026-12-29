package com.TrackFlow.shipment.controllers;

import com.TrackFlow.shipment.collections.CollectionDispatchService;
import com.TrackFlow.shipment.dtos.requests.GiveCollectionsRequest;
import com.TrackFlow.shipment.dtos.requests.ReceiveCollectionsRequest;
import com.TrackFlow.shipment.dtos.response.CityCollectionsResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Home collections", description = "Collections at home in the city of the logged-in dispatcher")
@RestController
@RequestMapping("/v1/api/shipment/dispatch/collections")
@RequiredArgsConstructor
public class CollectionDispatchController {

    private final CollectionDispatchService collectionDispatchService;

    @Operation(
            summary = "List the collections",
            description = "Visits to give to a driver, visits with a driver, and parcels to receive with their cash, "
                    + "per driver."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Collections of the city")
    })
    @GetMapping
    public CityCollectionsResponse getCollections() {
        return collectionDispatchService.findAll();
    }

    @Operation(
            summary = "Give visits to a driver, or change their driver",
            description = "Possible until the parcel is collected. All or nothing: one refused request refuses them all."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Visits given"),
            @ApiResponse(responseCode = "400", description = "Invalid request body, or not an active MOTORBIKE or VAN "
                    + "driver of the city", content = @Content),
            @ApiResponse(responseCode = "409", description = "Some requests are not planned in this city, or are too "
                    + "heavy for a motorbike: they are in collectionIds", content = @Content),
            @ApiResponse(responseCode = "503", description = "Identity service unavailable, nothing is saved",
                    content = @Content)
    })
    @PostMapping("/give")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void give(@Valid @RequestBody GiveCollectionsRequest request) {
        collectionDispatchService.give(request);
    }

    @Operation(
            summary = "Confirm parcels and their cash",
            description = "All or nothing. The other parcels stay in the name of the driver."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Parcels at the warehouse"),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content),
            @ApiResponse(responseCode = "409", description = "Some parcels are not to receive from this driver, or the "
                    + "amount is not their total: then the body has the expectedAmount", content = @Content)
    })
    @PostMapping("/receive")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void receive(@Valid @RequestBody ReceiveCollectionsRequest request) {
        collectionDispatchService.receive(request);
    }
}
