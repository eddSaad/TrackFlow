package com.TrackFlow.shipment.controllers;

import com.TrackFlow.shipment.customers.CustomerShipmentsService;
import com.TrackFlow.shipment.dtos.response.CustomerShipmentResponse;
import com.TrackFlow.shipment.dtos.response.CustomerShipmentsResponse;
import com.TrackFlow.shipment.entities.enums.ShipmentGroup;
import com.TrackFlow.shipment.services.interfaces.ShipmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Client Shipments", description = "Shipment operations available to clients")
@RestController
@RequestMapping("/v1/api/shipment/client")
@RequiredArgsConstructor
public class ClientShipmentController {

    /** Far above the real pages, so that the database never gets an offset that is too big. */
    private static final int MAX_PAGE = 1_000_000;

    private final ShipmentService shipmentService;
    private final CustomerShipmentsService customerShipmentsService;

    @Operation(
            summary = "List the shipments of the customer",
            description = "One page, latest first, with the number of shipments of each group "
                    + "and the parcels that he can take back at their origin agency."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "One page of shipments"),
            @ApiResponse(responseCode = "400", description = "Invalid group, page or size", content = @Content)
    })
    @GetMapping
    public CustomerShipmentsResponse find(
            @RequestParam(defaultValue = "ALL") ShipmentGroup group,
            @RequestParam(defaultValue = "0") @Min(0) @Max(MAX_PAGE) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return customerShipmentsService.find(group, page, size);
    }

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
