package com.TrackFlow.shipment.controllers;

import com.TrackFlow.shipment.desk.DeskService;
import com.TrackFlow.shipment.dtos.requests.GiveParcelsRequest;
import com.TrackFlow.shipment.dtos.requests.ReceiveParcelsRequest;
import com.TrackFlow.shipment.dtos.response.DeskResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Agency desk", description = "The work of the agency of the logged-in agent")
@RestController
@RequestMapping("/v1/api/shipment/agent/desk")
@RequiredArgsConstructor
public class DeskController {

    private final DeskService deskService;

    @Operation(
            summary = "List the parcels to send, arriving, ready and to give back",
            description = "Also the rounds of the city that are on the road."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Work of the agency"),
            @ApiResponse(responseCode = "403", description = "No agency is assigned to the agent", content = @Content)
    })
    @GetMapping
    public DeskResponse get() {
        return deskService.get();
    }

    @Operation(
            summary = "Give parcels to the driver of a round",
            description = "All or nothing: one refused parcel refuses the request."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Parcels given"),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content),
            @ApiResponse(responseCode = "403", description = "The round is in another city", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown round", content = @Content),
            @ApiResponse(responseCode = "409", description = "The round is back, or some parcels are not to send anymore",
                    content = @Content)
    })
    @PostMapping("/give")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void give(@Valid @RequestBody GiveParcelsRequest request) {
        deskService.give(request.roundId(), request.trackingNumbers());
    }

    @Operation(
            summary = "Confirm parcels that arrive at the agency",
            description = "All or nothing: one refused parcel refuses the request."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Parcels received"),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content),
            @ApiResponse(responseCode = "409", description = "Some parcels are not on the road to this agency",
                    content = @Content)
    })
    @PostMapping("/receive")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void receive(@Valid @RequestBody ReceiveParcelsRequest request) {
        deskService.receive(request.trackingNumbers());
    }
}
