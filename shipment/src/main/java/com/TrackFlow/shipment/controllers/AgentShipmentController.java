package com.TrackFlow.shipment.controllers;

import com.TrackFlow.shipment.dtos.requests.CancelRequest;
import com.TrackFlow.shipment.dtos.requests.CreateShipmentRequest;
import com.TrackFlow.shipment.dtos.requests.GiveBackRequest;
import com.TrackFlow.shipment.dtos.requests.QuoteRequest;
import com.TrackFlow.shipment.dtos.response.AgentShipmentResponse;
import com.TrackFlow.shipment.dtos.response.QuoteResponse;
import com.TrackFlow.shipment.services.interfaces.ShipmentService;
import com.TrackFlow.shipment.services.interfaces.ShipmentService.CreationResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Agent Shipments", description = "Shipment operations reserved for agents")
@RestController
@RequestMapping("/v1/api/shipment/agent")
@RequiredArgsConstructor
public class AgentShipmentController {

    private final ShipmentService shipmentService;

    @Operation(
            summary = "Get the price and the delivery date",
            description = "Computes the distance, the price and the expected delivery date from the agency of the agent. "
                    + "Nothing is saved."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Price and date"),
            @ApiResponse(responseCode = "400", description = "Invalid request body or destination agency",
                    content = @Content),
            @ApiResponse(responseCode = "403", description = "No agency is assigned to the agent", content = @Content),
            @ApiResponse(responseCode = "409", description = "The agency of the agent is not active", content = @Content),
            @ApiResponse(responseCode = "503", description = "Network service unavailable", content = @Content)
    })
    @PostMapping("/quote")
    public ResponseEntity<QuoteResponse> quote(@Valid @RequestBody QuoteRequest request) {
        return ResponseEntity.ok(shipmentService.quote(request));
    }

    @Operation(
            summary = "Create a shipment",
            description = "Creates a shipment received at the agency of the agent. The price, the date, the origin and "
                    + "the status are set by the server. cashReceived must be the total price. "
                    + "The same requestId sent again returns the first shipment."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Shipment created"),
            @ApiResponse(responseCode = "200", description = "Request already received, first shipment returned"),
            @ApiResponse(responseCode = "400", description = "Invalid request body or destination agency",
                    content = @Content),
            @ApiResponse(responseCode = "403", description = "No agency is assigned to the agent", content = @Content),
            @ApiResponse(responseCode = "409", description = "The ID belongs to another name, the agency of the agent is "
                    + "not active, the requestId was used by another agent, or cashReceived is not the total price: "
                    + "then the body has the expectedAmount", content = @Content),
            @ApiResponse(responseCode = "503", description = "Network or identity service unavailable", content = @Content)
    })
    @PostMapping
    public ResponseEntity<AgentShipmentResponse> create(@Valid @RequestBody CreateShipmentRequest request) {
        CreationResult result = shipmentService.create(request);
        return ResponseEntity.status(result.isNew() ? HttpStatus.CREATED : HttpStatus.OK).body(result.shipment());
    }

    @Operation(
            summary = "Get a shipment by tracking number (agent view)",
            description = "Every agent can read every shipment. allowedActions depends on the agent."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Shipment found"),
            @ApiResponse(responseCode = "404", description = "Shipment not found", content = @Content)
    })
    @GetMapping("/{trackingNumber}")
    public ResponseEntity<AgentShipmentResponse> get(
            @Parameter(description = "Shipment tracking number", required = true)
            @PathVariable String trackingNumber) {
        return ResponseEntity.ok(shipmentService.getForAgent(trackingNumber));
    }

    @Operation(
            summary = "Cancel a shipment",
            description = "Reserved for the agents of the origin agency, before the shipment leaves the origin warehouse. "
                    + "The refund is paid when the parcel is given back."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Shipment canceled"),
            @ApiResponse(responseCode = "400", description = "Missing or invalid refund", content = @Content),
            @ApiResponse(responseCode = "403", description = "The agent is not in the origin agency", content = @Content),
            @ApiResponse(responseCode = "404", description = "Shipment not found", content = @Content),
            @ApiResponse(responseCode = "409", description = "The status does not allow it, the parcel is on the road, "
                    + "or the refund is not the right one: then the body has the expectedAmount",
                    content = @Content)
    })
    @PostMapping("/{trackingNumber}/cancel")
    public ResponseEntity<AgentShipmentResponse> cancel(
            @Parameter(description = "Shipment tracking number", required = true)
            @PathVariable String trackingNumber,
            @Valid @RequestBody CancelRequest request) {
        return ResponseEntity.ok(shipmentService.cancel(trackingNumber, request.refund()));
    }

    @Operation(
            summary = "Hand over a parcel to the recipient",
            description = "Reserved for the agency where the parcel is ready to collect."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Shipment delivered"),
            @ApiResponse(responseCode = "403", description = "The parcel is in another agency", content = @Content),
            @ApiResponse(responseCode = "404", description = "Shipment not found", content = @Content),
            @ApiResponse(responseCode = "409", description = "The parcel is not ready to collect", content = @Content)
    })
    @PostMapping("/{trackingNumber}/hand-over")
    public ResponseEntity<AgentShipmentResponse> handOver(
            @Parameter(description = "Shipment tracking number", required = true)
            @PathVariable String trackingNumber) {
        return ResponseEntity.ok(shipmentService.handOver(trackingNumber));
    }

    @Operation(
            summary = "Send a parcel back to its origin agency",
            description = "Reserved for the agency where the parcel is, after the last day to collect it."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Shipment returning"),
            @ApiResponse(responseCode = "403", description = "The parcel is in another agency", content = @Content),
            @ApiResponse(responseCode = "404", description = "Shipment not found", content = @Content),
            @ApiResponse(responseCode = "409", description = "The parcel is not ready to collect, or the last day is not over",
                    content = @Content)
    })
    @PostMapping("/{trackingNumber}/send-back")
    public ResponseEntity<AgentShipmentResponse> sendBack(
            @Parameter(description = "Shipment tracking number", required = true)
            @PathVariable String trackingNumber) {
        return ResponseEntity.ok(shipmentService.sendBack(trackingNumber));
    }

    @Operation(
            summary = "Give a returned or canceled parcel back to the sender",
            description = "Reserved for the origin agency. The status does not change. The refund or the return fee is paid now."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Parcel given back"),
            @ApiResponse(responseCode = "400", description = "Missing or invalid amount", content = @Content),
            @ApiResponse(responseCode = "403", description = "The agent is not in the origin agency", content = @Content),
            @ApiResponse(responseCode = "404", description = "Shipment not found", content = @Content),
            @ApiResponse(responseCode = "409", description = "The parcel is not in its origin agency, was already given back, "
                    + "or the amount is not the right one: then the body has the expectedAmount",
                    content = @Content)
    })
    @PostMapping("/{trackingNumber}/give-back")
    public ResponseEntity<AgentShipmentResponse> giveBack(
            @Parameter(description = "Shipment tracking number", required = true)
            @PathVariable String trackingNumber,
            @Valid @RequestBody GiveBackRequest request) {
        return ResponseEntity.ok(shipmentService.giveBack(trackingNumber, request.amount()));
    }
}
