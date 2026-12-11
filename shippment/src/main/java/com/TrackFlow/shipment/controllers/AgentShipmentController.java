package com.TrackFlow.shipment.controllers;

import com.TrackFlow.shipment.dtos.requests.CreateShipmentRequest;
import com.TrackFlow.shipment.dtos.requests.UpdateStatusRequest;
import com.TrackFlow.shipment.dtos.response.ShipmentResponse;
import com.TrackFlow.shipment.services.interfaces.ShipmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// TODO: restrict the whole controller to AGENT role
@Tag(name = "Agent Shipments", description = "Shipment operations reserved for agents")
@RestController
@RequestMapping("/v1/api/shipment/agent")
public class AgentShipmentController {

    private final ShipmentService shipmentService;

    public AgentShipmentController(ShipmentService shipmentService) {
        this.shipmentService = shipmentService;
    }

    @Operation(
            summary = "Add a shipment",
            description = "Creates a new shipment from the provided data and returns it."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Shipment created",
                    content = @Content(schema = @Schema(implementation = ShipmentResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content)
    })
    @PostMapping("/add-shipment")
    public ResponseEntity<ShipmentResponse> addShipment(@Valid @RequestBody CreateShipmentRequest request) {
        ShipmentResponse response = shipmentService.addShipment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "Get a shipment by tracking number (agent view)",
            description = "Returns the full agent view of the shipment matching the given tracking number."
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
        ShipmentResponse response = shipmentService.getShipmentByTrackingNumberForAgent(trackingNumber);
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Update shipment status",
            description = "Updates the status of an existing shipment and returns the updated shipment."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Status updated",
                    content = @Content(schema = @Schema(implementation = ShipmentResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request body or invalid status transition", content = @Content),
            @ApiResponse(responseCode = "404", description = "Shipment not found", content = @Content)
    })
    @PatchMapping("/updateStatus")
    public ResponseEntity<ShipmentResponse> updateShipmentStatus(
            @RequestBody @Valid UpdateStatusRequest request) {
        ShipmentResponse response = shipmentService.updateShipmentStatus(request);
        return ResponseEntity.ok(response);
    }
}