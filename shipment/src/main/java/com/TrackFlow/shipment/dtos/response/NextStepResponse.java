package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.AgencySnapshot;
import com.TrackFlow.shipment.entities.NextStep;
import com.TrackFlow.shipment.entities.enums.NextStepType;

/** The city and the agency where the parcel must finally arrive. */
public record NextStepResponse(NextStepType type, String cityCode, String agencyName) {

    public static NextStepResponse from(NextStep step) {
        AgencySnapshot target = step.target();
        return target == null
                ? new NextStepResponse(step.type(), null, null)
                : new NextStepResponse(step.type(), target.cityCode(), target.agencyName());
    }
}
