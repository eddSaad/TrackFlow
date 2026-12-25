package com.TrackFlow.shipment.controllers;

import com.TrackFlow.shipment.dtos.requests.DeliverRequest;
import com.TrackFlow.shipment.dtos.requests.FailDeliveryRequest;
import com.TrackFlow.shipment.dtos.requests.TakeParcelsRequest;
import com.TrackFlow.shipment.dtos.response.DriverDeliveriesResponse;
import com.TrackFlow.shipment.dtos.response.DriverDeliveriesResponse.ToBringBack;
import com.TrackFlow.shipment.dtos.response.DriverTransportResponse;
import com.TrackFlow.shipment.homes.DriverDeliveryService;
import com.TrackFlow.shipment.transport.DriverTransportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Driver", description = "The work of the logged-in driver")
@RestController
@RequestMapping("/v1/api/shipment/driver")
@RequiredArgsConstructor
public class DriverController {

    private final DriverDeliveryService driverDeliveryService;
    private final DriverTransportService driverTransportService;

    @Operation(summary = "List the home deliveries to take, to deliver and to bring back")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Home deliveries of the driver")
    })
    @GetMapping("/deliveries")
    public DriverDeliveriesResponse getDeliveries() {
        return driverDeliveryService.findAll();
    }

    @Operation(
            summary = "Take parcels at the warehouse",
            description = "All or nothing: one refused parcel refuses the request."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Parcels out for delivery"),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content),
            @ApiResponse(responseCode = "409", description = "Some parcels are not to take by this driver",
                    content = @Content)
    })
    @PostMapping("/deliveries/take")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void take(@Valid @RequestBody TakeParcelsRequest request) {
        driverDeliveryService.take(request.trackingNumbers());
    }

    @Operation(summary = "Deliver a parcel", description = "The name is required when another person receives it.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Parcel delivered"),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content),
            @ApiResponse(responseCode = "404", description = "Not a parcel of this driver", content = @Content),
            @ApiResponse(responseCode = "409", description = "The driver is not delivering this parcel now",
                    content = @Content)
    })
    @PostMapping("/deliveries/{trackingNumber}/delivered")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deliver(@PathVariable String trackingNumber, @Valid @RequestBody DeliverRequest request) {
        driverDeliveryService.deliver(trackingNumber, request);
    }

    @Operation(
            summary = "Report a failed delivery",
            description = "The driver keeps the parcel until the dispatcher confirms it at the warehouse."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "What happens to the parcel next"),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content),
            @ApiResponse(responseCode = "404", description = "Not a parcel of this driver", content = @Content),
            @ApiResponse(responseCode = "409", description = "The driver is not delivering this parcel now",
                    content = @Content)
    })
    @PostMapping("/deliveries/{trackingNumber}/failed")
    public ToBringBack fail(@PathVariable String trackingNumber, @Valid @RequestBody FailDeliveryRequest request) {
        return driverDeliveryService.fail(trackingNumber, request.reason());
    }

    @Operation(summary = "Get the round or the trip of the driver")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Transport on the road"),
            @ApiResponse(responseCode = "204", description = "The driver is not on the road", content = @Content)
    })
    @GetMapping("/transport")
    public ResponseEntity<DriverTransportResponse> getTransport() {
        return driverTransportService.findOnRoad()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
