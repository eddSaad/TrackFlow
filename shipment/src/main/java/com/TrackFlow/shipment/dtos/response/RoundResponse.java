package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.Transport;
import com.TrackFlow.shipment.entities.enums.TransportState;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** A planned round without transport has the state TO_PREPARE, no id and no driver. */
public record RoundResponse(
        UUID id,
        @JsonFormat(pattern = "HH:mm") LocalTime time,
        TransportState state,
        DriverResponse driver,
        List<AgencyStopResponse> agencies
) {

    public static RoundResponse started(Transport round, List<AgencyStopResponse> agencies) {
        return new RoundResponse(round.getId(), round.getScheduledAt().toLocalTime(), round.state(),
                DriverResponse.of(round), agencies);
    }

    public static RoundResponse toPrepare(LocalTime time, List<AgencyStopResponse> agencies) {
        return new RoundResponse(null, time, TransportState.TO_PREPARE, null, agencies);
    }
}
