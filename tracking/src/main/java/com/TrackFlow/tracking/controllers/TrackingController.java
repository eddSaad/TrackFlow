package com.TrackFlow.tracking.controllers;

import com.TrackFlow.tracking.dtos.AgentTrackingEventResponse;
import com.TrackFlow.tracking.dtos.CustomerTrackingEventResponse;
import com.TrackFlow.tracking.services.TrackingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/v1/api/tracking")
@Tag(
        name = "Tracking",
        description = "Shipment tracking history. Exposes the chronological list of tracking events "
                + "(status changes, location scans, delivery attempts) for a shipment, "
                + "with separate endpoints for customers and agents."
)
@SecurityRequirement(name = "bearerAuth")
public class TrackingController {

    private final TrackingService trackingService;

    public TrackingController(TrackingService trackingService) {
        this.trackingService = trackingService;
    }

    @Operation(
            summary = "Get shipment history (customer)",
            description = "Returns the tracking events of a shipment identified by its tracking number. "
                    + "The customer is identified from the `customerId` claim of the JWT, and only "
                    + "shipments belonging to that customer can be retrieved. The name of the agency and the employee are not shown."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tracking events retrieved successfully",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = CustomerTrackingEventResponse.class))
                    )
            ),
            @ApiResponse(responseCode = "400", description = "Invalid or blank tracking number", content = @Content),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
            @ApiResponse(responseCode = "403",
                    description = "Missing/invalid `customerId` claim, or the shipment does not belong to the customer",
                    content = @Content),
            @ApiResponse(responseCode = "404", description = "No shipment found for this tracking number", content = @Content)
    })
    @GetMapping(value = "/customer/shipment-historique/{trackingNumber}",
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<CustomerTrackingEventResponse>> getShipmentHistorizes(
            @Parameter(description = "Unique tracking number of the shipment", example = "TF-2026-000123", required = true)
            @NotBlank @PathVariable String trackingNumber,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt
    ) {
        UUID customerId = extractCustomerId(jwt);

        return ResponseEntity.ok(
                trackingService.getShipmentHistorizesByTrackingNumberForCustomer(
                        trackingNumber, customerId
                )
        );
    }

    @Operation(
            summary = "Get shipment history (agent)",
            description = "Returns the full tracking events of any shipment by tracking number. "
                    + "Intended for internal agents: no ownership check is applied."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tracking events retrieved successfully",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = AgentTrackingEventResponse.class))
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content),
            @ApiResponse(responseCode = "403", description = "Caller does not have the agent role", content = @Content),
            @ApiResponse(responseCode = "404", description = "No shipment found for this tracking number", content = @Content)
    })
    @GetMapping(value = "/agent/shipment-historique/{trackingNumber}",
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<AgentTrackingEventResponse>> getShipmentHistorizesForAgent(
            @Parameter(description = "Unique tracking number of the shipment", example = "TF-2026-000123", required = true)
            @NotBlank @PathVariable String trackingNumber
    ) {
        return ResponseEntity.ok(
                trackingService.getShipmentHistorizesByTrackingNumberForAgent(trackingNumber)
        );
    }

    private UUID extractCustomerId(Jwt jwt) {
        String claim = jwt.getClaimAsString("customerId");
        if (claim == null) {
            throw new AccessDeniedException("Missing customerId claim");
        }
        try {
            return UUID.fromString(claim);
        } catch (IllegalArgumentException e) {
            throw new AccessDeniedException("Invalid customerId claim");
        }
    }
}