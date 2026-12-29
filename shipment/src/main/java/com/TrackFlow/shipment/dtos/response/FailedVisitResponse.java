package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.CollectionRequest;
import com.TrackFlow.shipment.entities.enums.ClosingReason;
import com.TrackFlow.shipment.entities.enums.CollectionState;

/**
 * What happens after a failed visit: PLANNED for another driver, TO_CALL_AGAIN for a new day,
 * or CLOSED with its reason.
 */
public record FailedVisitResponse(CollectionState next, ClosingReason closingReason, int missedVisits) {

    public static FailedVisitResponse from(CollectionRequest request) {
        return new FailedVisitResponse(request.getState(), request.getClosingReason(), request.getMissedVisits());
    }
}
