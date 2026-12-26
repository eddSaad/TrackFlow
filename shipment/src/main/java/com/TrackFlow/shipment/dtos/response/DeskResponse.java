package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.CashAmount;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.Transport;
import com.TrackFlow.shipment.entities.TransportLine;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** The work of one agency. */
public record DeskResponse(
        List<DeskParcelResponse> toSend,
        List<Arriving> arriving,
        List<Ready> ready,
        List<GiveBack> giveBack,
        List<Round> rounds
) {

    /** Missing when the driver came back without the parcel and the agency did not confirm it. */
    public record Arriving(@JsonUnwrapped DeskParcelResponse parcel, boolean missing) {

        public static Arriving from(TransportLine line) {
            return new Arriving(DeskParcelResponse.withCollector(line.getShipment()), line.isMissing());
        }
    }

    public record Ready(@JsonUnwrapped DeskParcelResponse parcel, LocalDate lastDayToCollect, int calls) {

        public static Ready from(Shipment shipment, int calls) {
            return new Ready(DeskParcelResponse.withCollector(shipment), shipment.getLastDayToCollect(), calls);
        }
    }

    /** The settlement is the refund or the return fee, paid when the sender takes the parcel. */
    public record GiveBack(@JsonUnwrapped DeskParcelResponse parcel, CashAmount settlement) {

        public static GiveBack from(Shipment shipment) {
            return new GiveBack(DeskParcelResponse.withSender(shipment), shipment.settlement().orElseThrow());
        }
    }

    /** A round of the city that is on the road. */
    public record Round(UUID id, @JsonFormat(pattern = "HH:mm") LocalTime time, String driverName) {

        public static Round from(Transport round) {
            return new Round(round.getId(), round.getScheduledAt().toLocalTime(), round.getDriverName());
        }
    }
}
