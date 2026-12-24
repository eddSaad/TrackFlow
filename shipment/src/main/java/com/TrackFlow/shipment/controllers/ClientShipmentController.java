package com.TrackFlow.shipment.controllers;

import com.TrackFlow.shipment.dtos.response.CustomerShipmentResponse;
import com.TrackFlow.shipment.services.interfaces.ShipmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Client Shipments", description = "Shipment operations available to clients")
@RestController
@RequestMapping("/v1/api/shipment/client")
@RequiredArgsConstructor
public class ClientShipmentController {

    private final ShipmentService shipmentService;

    @Operation(
            summary = "Track a shipment (client view)",
            description = "Returns one of the shipments of the customer, without employee data and internal ids."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Shipment found"),
            @ApiResponse(responseCode = "404", description = "Shipment not found", content = @Content)
    })
    @GetMapping("/{trackingNumber}")
    public ResponseEntity<CustomerShipmentResponse> get(
            @Parameter(description = "Shipment tracking number", required = true)
            @PathVariable String trackingNumber) {
        return ResponseEntity.ok(shipmentService.getForCustomer(trackingNumber));
    }
}
