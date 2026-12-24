package com.TrackFlow.shipment.controllers;

import com.TrackFlow.shipment.desk.CallService;
import com.TrackFlow.shipment.dtos.requests.AddCallRequest;
import com.TrackFlow.shipment.dtos.response.CallResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Recipient calls", description = "Calls of the agents to the recipient of a parcel")
@RestController
@RequestMapping("/v1/api/shipment/agent/{trackingNumber}/calls")
@RequiredArgsConstructor
public class CallController {

    private final CallService callService;

    @Operation(
            summary = "List the calls of a shipment",
            description = "Every agent can read them."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Calls, the oldest first"),
            @ApiResponse(responseCode = "404", description = "Shipment not found", content = @Content)
    })
    @GetMapping
    public List<CallResponse> findAll(@PathVariable String trackingNumber) {
        return callService.findAll(trackingNumber);
    }

    @Operation(
            summary = "Add a call",
            description = "Reserved for the agency where the parcel is ready to collect. The status does not change."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Call added"),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content),
            @ApiResponse(responseCode = "403", description = "The parcel is in another agency", content = @Content),
            @ApiResponse(responseCode = "404", description = "Shipment not found", content = @Content),
            @ApiResponse(responseCode = "409", description = "The parcel is not ready to collect", content = @Content)
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CallResponse add(@PathVariable String trackingNumber, @Valid @RequestBody AddCallRequest request) {
        return callService.add(trackingNumber, request);
    }
}
