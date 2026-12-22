package com.TrackFlow.shipment.controllers;

import com.TrackFlow.shipment.dtos.response.ShipmentResponse;
import com.TrackFlow.shipment.services.interfaces.ShipmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// TODO: restrict the whole controller to CLIENT role
@Tag(name = "Client Shipments", description = "Shipment operations available to clients")
@RestController
@RequestMapping("/v1/api/shipment/client")
public class ClientShipmentController {

    private final ShipmentService shipmentService;

    public ClientShipmentController(ShipmentService shipmentService) {
        this.shipmentService = shipmentService;
    }

    @Operation(
            summary = "Track a shipment (client view)",
            description = "Returns the client view of the shipment matching the given tracking number."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Shipment found",
                    content = @Content(schema = @Schema(implementation = ShipmentResponse.class))
            ),
            @ApiResponse(responseCode = "404", description = "Shipment not found", content = @Content)
    })
    @GetMapping("/{trackingNumber}")
    public ResponseEntity<ShipmentResponse> getShipmentByTrackingNumber(
            @Parameter(description = "Shipment tracking number", required = true)
            @PathVariable String trackingNumber) {
        ShipmentResponse response = shipmentService.getShipmentByTrackingNumberForClient(trackingNumber);
        return ResponseEntity.ok(response);
    }
}