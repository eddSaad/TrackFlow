package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.RecipientCall;
import com.TrackFlow.shipment.entities.enums.CallResult;

import java.time.Instant;

public record CallResponse(CallResult result, String note, String agentName, Instant calledAt) {

    public static CallResponse from(RecipientCall call) {
        return new CallResponse(call.getResult(), call.getNote(), call.getAgentName(), call.getCalledAt());
    }
}
