package com.TrackFlow.shipment.dtos.response;

import java.util.List;

/** The collection requests of one agency. finishedToday has the collected and the closed ones, latest first. */
public record AgencyCollectionsResponse(
        List<CollectionResponse> planned,
        List<CollectionResponse> toCallAgain,
        List<CollectionResponse> finishedToday
) {
}
