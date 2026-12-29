package com.TrackFlow.shipment.controllers;

import com.TrackFlow.shipment.collections.DriverCollectionService;
import com.TrackFlow.shipment.dtos.requests.CollectParcelRequest;
import com.TrackFlow.shipment.dtos.requests.FailVisitRequest;
import com.TrackFlow.shipment.dtos.requests.QuoteCollectionRequest;
import com.TrackFlow.shipment.dtos.response.CollectResponse;
import com.TrackFlow.shipment.dtos.response.DriverCollectionsResponse;
import com.TrackFlow.shipment.dtos.response.FailedVisitResponse;
import com.TrackFlow.shipment.dtos.response.QuoteResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Driver collections", description = "Visits of the logged-in driver at the home of the senders")
@RestController
@RequestMapping("/v1/api/shipment/driver/collections")
@RequiredArgsConstructor
public class DriverCollectionController {

    private final DriverCollectionService driverCollectionService;

    @Operation(summary = "List the planned visits, the parcels to bring back and the cash of the driver")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Collections of the driver")
    })
    @GetMapping
    public DriverCollectionsResponse getCollections() {
        return driverCollectionService.findAll();
    }

    @Operation(summary = "Get the price for the real weight", description = "Nothing is saved.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Price and date"),
            @ApiResponse(responseCode = "400", description = "Invalid weight, or destination agency not active anymore",
                    content = @Content),
            @ApiResponse(responseCode = "404", description = "Not a visit of this driver", content = @Content),
            @ApiResponse(responseCode = "409", description = "The visit is not planned anymore, or the parcel is too "
                    + "heavy for the driver", content = @Content),
            @ApiResponse(responseCode = "503", description = "Network service unavailable", content = @Content)
    })
    @PostMapping("/{id}/quote")
    public QuoteResponse quote(@PathVariable UUID id, @Valid @RequestBody QuoteCollectionRequest request) {
        return driverCollectionService.quote(id, request.weightKg());
    }

    @Operation(
            summary = "Collect a parcel and its cash",
            description = "Creates the shipment. The same visit collected again returns the first shipment."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Shipment created, or already created"),
            @ApiResponse(responseCode = "400", description = "Invalid request body, ID not checked, or destination "
                    + "agency not active anymore", content = @Content),
            @ApiResponse(responseCode = "404", description = "Not a visit of this driver", content = @Content),
            @ApiResponse(responseCode = "409", description = "The visit is not planned anymore, the parcel is too heavy "
                    + "for the driver, or cashReceived is not the price: then the body has the expectedAmount",
                    content = @Content),
            @ApiResponse(responseCode = "503", description = "Network service unavailable, nothing is saved",
                    content = @Content)
    })
    @PostMapping("/{id}/collect")
    public CollectResponse collect(@PathVariable UUID id, @Valid @RequestBody CollectParcelRequest request) {
        return driverCollectionService.collect(id, request);
    }

    @Operation(summary = "Report a failed visit")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "What happens to the request next"),
            @ApiResponse(responseCode = "400", description = "Invalid request body, or TOO_HEAVY for a van",
                    content = @Content),
            @ApiResponse(responseCode = "404", description = "Not a visit of this driver", content = @Content),
            @ApiResponse(responseCode = "409", description = "The visit is not planned anymore", content = @Content)
    })
    @PostMapping("/{id}/failed")
    public FailedVisitResponse fail(@PathVariable UUID id, @Valid @RequestBody FailVisitRequest request) {
        return driverCollectionService.fail(id, request.reason());
    }
}
