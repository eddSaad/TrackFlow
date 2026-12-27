package com.TrackFlow.shipment.controllers;

import com.TrackFlow.shipment.customers.PublicShipmentService;
import com.TrackFlow.shipment.dtos.response.PublicShipmentResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Public Shipments", description = "Tracking of a parcel without login")
@RestController
@RequestMapping("/v1/api/shipment/public")
@RequiredArgsConstructor
public class PublicShipmentController {

    private final PublicShipmentService publicShipmentService;

    @Operation(
            summary = "Follow a parcel without login",
            description = "Gives the status, the two cities and the expected date, and no personal data. "
                    + "Small letters and spaces around the number are accepted."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Shipment found"),
            @ApiResponse(responseCode = "404", description = "Unknown number or wrong format", content = @Content)
    })
    @GetMapping("/{trackingNumber}")
    public PublicShipmentResponse get(@PathVariable String trackingNumber) {
        return publicShipmentService.find(trackingNumber);
    }
}
