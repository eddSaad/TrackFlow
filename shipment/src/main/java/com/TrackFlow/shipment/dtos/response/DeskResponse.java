package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.Transport;
import com.TrackFlow.shipment.entities.TransportLine;
import com.TrackFlow.shipment.entities.enums.MoveReason;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** The work of one agency. */
public record DeskResponse(
        List<ParcelResponse> toSend,
        List<Arriving> arriving,
        List<Ready> ready,
        List<ParcelResponse> giveBack,
        List<Round> rounds
) {

    /** Missing when the driver came back without the parcel and the agency did not confirm it. */
    public record Arriving(String trackingNumber, BigDecimal weightKg, MoveReason reason, boolean missing) {

        public static Arriving from(TransportLine line) {
            Shipment shipment = line.getShipment();
            return new Arriving(shipment.getTrackingNumber(), shipment.getWeightKg(), shipment.moveReason(),
                    line.isMissing());
        }
    }

    public record Ready(String trackingNumber, BigDecimal weightKg, LocalDate lastDayToCollect, int calls) {

        public static Ready from(Shipment shipment, int calls) {
            return new Ready(shipment.getTrackingNumber(), shipment.getWeightKg(), shipment.getLastDayToCollect(), calls);
        }
    }

    /** A round of the city that is on the road. */
    public record Round(UUID id, @JsonFormat(pattern = "HH:mm") LocalTime time, String driverName) {

        public static Round from(Transport round) {
            return new Round(round.getId(), round.getScheduledAt().toLocalTime(), round.getDriverName());
        }
    }
}
