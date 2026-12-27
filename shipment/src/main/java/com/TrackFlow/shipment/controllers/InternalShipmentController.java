package com.TrackFlow.shipment.controllers;

import com.TrackFlow.shipment.customers.ShipmentEmailDataService;
import com.TrackFlow.shipment.dtos.response.ShipmentEmailResponse;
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

@Tag(name = "Internal Shipments", description = "Reserved for the other services")
@RestController
@RequestMapping("/v1/api/shipment/internal")
@RequiredArgsConstructor
public class InternalShipmentController {

    private final ShipmentEmailDataService shipmentEmailDataService;

    @Operation(summary = "Get the data of an email about a shipment")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Data of the email"),
            @ApiResponse(responseCode = "403", description = "Caller is not a service", content = @Content),
            @ApiResponse(responseCode = "404", description = "Shipment not found", content = @Content),
            @ApiResponse(responseCode = "503", description = "Network service unavailable", content = @Content)
    })
    @GetMapping("/{trackingNumber}/email")
    public ShipmentEmailResponse getEmailData(@PathVariable String trackingNumber) {
        return shipmentEmailDataService.find(trackingNumber);
    }
}
