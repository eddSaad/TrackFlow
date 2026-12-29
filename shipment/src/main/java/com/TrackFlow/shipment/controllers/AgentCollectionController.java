package com.TrackFlow.shipment.controllers;

import com.TrackFlow.shipment.collections.AgentCollectionService;
import com.TrackFlow.shipment.collections.AgentCollectionService.RecordResult;
import com.TrackFlow.shipment.dtos.requests.CreateCollectionRequest;
import com.TrackFlow.shipment.dtos.requests.PlanVisitRequest;
import com.TrackFlow.shipment.dtos.response.AgencyCollectionsResponse;
import com.TrackFlow.shipment.dtos.response.CollectionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Agent collections", description = "Collections at home recorded by the agency of the logged-in agent")
@RestController
@RequestMapping("/v1/api/shipment/agent/collections")
@RequiredArgsConstructor
public class AgentCollectionController {

    private final AgentCollectionService agentCollectionService;

    @Operation(
            summary = "Record a collection request",
            description = "No shipment is created: the driver creates it at the door. "
                    + "The same requestId sent again returns the first request."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Request recorded"),
            @ApiResponse(responseCode = "200", description = "Request already received, first one returned"),
            @ApiResponse(responseCode = "400", description = "Invalid request body, visit day or destination agency",
                    content = @Content),
            @ApiResponse(responseCode = "403", description = "No agency is assigned to the agent", content = @Content),
            @ApiResponse(responseCode = "409", description = "The ID belongs to another name, the agency of the agent is "
                    + "not active, or the requestId was used by another agent", content = @Content),
            @ApiResponse(responseCode = "503", description = "Network or identity service unavailable", content = @Content)
    })
    @PostMapping
    public ResponseEntity<CollectionResponse> create(@Valid @RequestBody CreateCollectionRequest request) {
        RecordResult result = agentCollectionService.create(request);
        return ResponseEntity.status(result.isNew() ? HttpStatus.CREATED : HttpStatus.OK).body(result.collection());
    }

    @Operation(summary = "List the requests that are planned, to call again, and finished today")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Requests of the agency")
    })
    @GetMapping
    public AgencyCollectionsResponse getCollections() {
        return agentCollectionService.findAll();
    }

    @Operation(summary = "Plan a new visit", description = "Only after a missed visit. The request has no driver again.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Visit planned"),
            @ApiResponse(responseCode = "400", description = "Invalid request body or visit day", content = @Content),
            @ApiResponse(responseCode = "404", description = "Not a request of this agency", content = @Content),
            @ApiResponse(responseCode = "409", description = "The request is not to call again", content = @Content)
    })
    @PutMapping("/{id}/visit")
    public CollectionResponse planVisit(@PathVariable UUID id, @Valid @RequestBody PlanVisitRequest request) {
        return agentCollectionService.planVisit(id, request);
    }

    @Operation(summary = "Cancel a request", description = "Possible until the parcel is collected. Nothing is paid.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Request canceled"),
            @ApiResponse(responseCode = "404", description = "Not a request of this agency", content = @Content),
            @ApiResponse(responseCode = "409", description = "The parcel is already collected, or the request closed",
                    content = @Content)
    })
    @PostMapping("/{id}/cancel")
    public CollectionResponse cancel(@PathVariable UUID id) {
        return agentCollectionService.cancel(id);
    }
}
