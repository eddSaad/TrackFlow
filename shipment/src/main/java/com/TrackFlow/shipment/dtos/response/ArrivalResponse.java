package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.Transport;
import com.TrackFlow.shipment.entities.TransportLine;
import com.TrackFlow.shipment.entities.enums.LineDirection;
import com.TrackFlow.shipment.entities.enums.TransportState;
import com.TrackFlow.shipment.entities.enums.TransportType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * A transport with the parcels that must still be confirmed at the warehouse.
 * The planned day and time are only for a round.
 */
public record ArrivalResponse(
        UUID id,
        TransportType type,
        TransportState state,
        String startCityCode,
        LocalDateTime scheduledAt,
        Instant departure,
        DriverResponse driver,
        List<Parcel> parcels
) {

    /** The agency is null for a trip. For TO_AGENCY, it is the agency where the driver could not leave the parcel. */
    public record Parcel(
            String trackingNumber,
            BigDecimal weightKg,
            LineDirection direction,
            String agencyName,
            boolean missing,
            NextStepResponse nextStep
    ) {

        private static Parcel from(TransportLine line, String cityCode) {
            Shipment shipment = line.getShipment();
            return new Parcel(shipment.getTrackingNumber(), shipment.getWeightKg(), line.getDirection(),
                    line.getAgency() == null ? null : line.getAgency().agencyName(), line.isMissing(),
                    NextStepResponse.from(shipment.nextStepAfterArrival(cityCode)));
        }
    }

    public static ArrivalResponse from(Transport transport, List<TransportLine> lines) {
        return new ArrivalResponse(transport.getId(), transport.getType(), transport.state(),
                transport.getStartCityCode(), transport.getScheduledAt(), transport.getDeparture(),
                DriverResponse.of(transport),
                lines.stream().map(line -> Parcel.from(line, transport.arrivalCityCode())).toList());
    }
}
