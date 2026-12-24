package com.TrackFlow.shipment.controllers;

import com.TrackFlow.shipment.dtos.requests.ConfirmArrivalRequest;
import com.TrackFlow.shipment.dtos.requests.StartRoundRequest;
import com.TrackFlow.shipment.dtos.requests.StartTripRequest;
import com.TrackFlow.shipment.dtos.response.ArrivalResponse;
import com.TrackFlow.shipment.dtos.response.RoundResponse;
import com.TrackFlow.shipment.dtos.response.TripResponse;
import com.TrackFlow.shipment.dtos.response.TripsResponse;
import com.TrackFlow.shipment.transport.ArrivalService;
import com.TrackFlow.shipment.transport.RoundService;
import com.TrackFlow.shipment.transport.TripService;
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
import java.util.UUID;

@Tag(name = "Dispatch", description = "Rounds, trips and arrivals, always in the city of the logged-in dispatcher")
@RestController
@RequestMapping("/v1/api/shipment/dispatch")
@RequiredArgsConstructor
public class DispatchController {

    private final RoundService roundService;
    private final TripService tripService;
    private final ArrivalService arrivalService;

    @Operation(
            summary = "List the rounds of today",
            description = "The planned times without transport are TO_PREPARE. Only the first of them has "
                    + "the parcels that wait now."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Rounds, by time")
    })
    @GetMapping("/rounds")
    public List<RoundResponse> getRounds() {
        return roundService.findToday();
    }

    @Operation(
            summary = "Start a round",
            description = "Loads all the parcels of the warehouse that go to an agency of the city, maybe none."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Round started"),
            @ApiResponse(responseCode = "400", description = "Invalid request body, or not an active VAN driver of the city",
                    content = @Content),
            @ApiResponse(responseCode = "409", description = "A round exists for this time, the driver is on the road, or a parcel was "
                    + "changed at the same moment",
                    content = @Content),
            @ApiResponse(responseCode = "503", description = "Identity service unavailable, nothing is saved",
                    content = @Content)
    })
    @PostMapping("/rounds")
    @ResponseStatus(HttpStatus.CREATED)
    public RoundResponse startRound(@Valid @RequestBody StartRoundRequest request) {
        return roundService.start(request);
    }

    @Operation(summary = "List the parcels that wait for a trip, per city, and the trips started today")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Destinations and trips")
    })
    @GetMapping("/trips")
    public TripsResponse getTrips() {
        return tripService.findToday();
    }

    @Operation(
            summary = "Start a trip with the chosen parcels",
            description = "All or nothing: one refused parcel refuses the trip."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Trip started"),
            @ApiResponse(responseCode = "400", description = "Invalid request body, or not an active INTERCITY driver of the city",
                    content = @Content),
            @ApiResponse(responseCode = "409", description = "Some parcels cannot leave to this city, or the driver is on the road",
                    content = @Content),
            @ApiResponse(responseCode = "503", description = "Identity service unavailable, nothing is saved",
                    content = @Content)
    })
    @PostMapping("/trips")
    @ResponseStatus(HttpStatus.CREATED)
    public TripResponse startTrip(@Valid @RequestBody StartTripRequest request) {
        return tripService.start(request);
    }

    @Operation(
            summary = "List the transports that arrive here",
            description = "They are on the road, or some of their parcels are still not confirmed."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Transports with the parcels to confirm")
    })
    @GetMapping("/arrivals")
    public List<ArrivalResponse> getArrivals() {
        return arrivalService.findArrivals();
    }

    @Operation(
            summary = "Confirm the parcels of a transport that is back",
            description = "The other parcels become missing, and can be confirmed later. The list can be empty."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Parcels confirmed"),
            @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content),
            @ApiResponse(responseCode = "403", description = "The transport arrives in another city", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown transport", content = @Content),
            @ApiResponse(responseCode = "409", description = "Some parcels are not in this transport anymore",
                    content = @Content)
    })
    @PostMapping("/arrivals/{transportId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmArrival(@PathVariable UUID transportId, @Valid @RequestBody ConfirmArrivalRequest request) {
        arrivalService.confirm(transportId, request.trackingNumbers());
    }
}
