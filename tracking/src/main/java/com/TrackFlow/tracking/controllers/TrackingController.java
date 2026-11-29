package com.TrackFlow.tracking.controllers;

import com.TrackFlow.tracking.dtos.TrackingEventResponse;
import com.TrackFlow.tracking.services.TrackingService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class TrackingController {

    private final TrackingService trackingService;

    public TrackingController(TrackingService trackingService){
        this.trackingService = trackingService;
    }

    @GetMapping("/customer/shipment-historique/{trackingNumber}")
    public ResponseEntity<List<TrackingEventResponse>> getShipmentHistorizes(
            @NotBlank @PathVariable String trackingNumber,
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID customerId = extractCustomerId(jwt);

        return ResponseEntity.ok(
                trackingService.getShipmentHistorizesByTrackingNumberForCustomer(
                        trackingNumber, customerId
                )
        );
    }

    @GetMapping("/agent/shipment-historique/{trackingNumber}")
    public ResponseEntity<List<TrackingEventResponse>> getShipmentHistorizesForAgent(
            @PathVariable String trackingNumber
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
