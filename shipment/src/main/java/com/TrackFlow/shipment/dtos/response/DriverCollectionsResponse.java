package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.CollectionRequest;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.entities.enums.HalfDay;
import com.TrackFlow.shipment.entities.enums.IdType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** The visits of a driver, the parcels that he must bring to the warehouse, and the cash that he has now. */
public record DriverCollectionsResponse(
        List<PlannedVisit> planned,
        List<CollectedParcelResponse> toBringBack,
        BigDecimal cash
) {

    /** The only answer with the ID number: the driver compares it with the ID card. */
    public record PlannedVisit(
            UUID id,
            LocalDate visitDay,
            HalfDay halfDay,
            boolean late,
            PersonResponse sender,
            IdType idType,
            String idNumber,
            String collectionAddress,
            String cityCode,
            TargetAgencyResponse destination,
            DeliveryMode deliveryMode,
            boolean moreThan20Kg
    ) {

        public static PlannedVisit from(CollectionRequest request, boolean late) {
            return new PlannedVisit(request.getId(), request.getVisitDay(), request.getHalfDay(), late,
                    PersonResponse.senderOf(request), request.getSender().idType(), request.getSender().idNumber(),
                    request.getCollectionAddress(), request.getOrigin().cityCode(),
                    TargetAgencyResponse.of(request.getDestination()), request.getDeliveryMode(),
                    request.isMoreThan20Kg());
        }

        /** Without personal data. */
        @Override
        public String toString() {
            return "PlannedVisit[id=" + id + "]";
        }
    }
}
