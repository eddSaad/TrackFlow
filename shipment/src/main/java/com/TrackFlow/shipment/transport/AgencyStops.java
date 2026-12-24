package com.TrackFlow.shipment.transport;

import com.TrackFlow.shipment.dtos.response.AgencyStopResponse;
import com.TrackFlow.shipment.dtos.response.ParcelResponse;
import com.TrackFlow.shipment.entities.AgencySnapshot;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.TransportLine;
import com.TrackFlow.shipment.entities.enums.LineDirection;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Groups the parcels of a round by agency. */
final class AgencyStops {

    private AgencyStops() {
    }

    static List<AgencyStopResponse> ofLines(List<TransportLine> lines) {
        return group(lines.stream()
                .map(line -> new Move(line.getAgency(), line.getDirection(), line.getShipment())));
    }

    /** The parcels that would leave with a round now. */
    static List<AgencyStopResponse> ofWaiting(List<Shipment> inWarehouse, List<Shipment> inAgencies) {
        return group(Stream.concat(
                inWarehouse.stream().map(parcel ->
                        new Move(parcel.nextStep().target(), LineDirection.TO_AGENCY, parcel)),
                inAgencies.stream().map(parcel ->
                        new Move(parcel.currentAgency(), LineDirection.FROM_AGENCY, parcel))));
    }

    private static List<AgencyStopResponse> group(Stream<Move> moves) {
        return moves.collect(Collectors.groupingBy(move -> move.agency().agencyId())).values().stream()
                .map(AgencyStops::toStop)
                .sorted(Comparator.comparing(AgencyStopResponse::agencyName))
                .toList();
    }

    private static AgencyStopResponse toStop(List<Move> moves) {
        AgencySnapshot agency = moves.getFirst().agency();
        return new AgencyStopResponse(agency.agencyId(), agency.agencyName(),
                parcels(moves, LineDirection.TO_AGENCY), parcels(moves, LineDirection.FROM_AGENCY));
    }

    private static List<ParcelResponse> parcels(List<Move> moves, LineDirection direction) {
        return moves.stream()
                .filter(move -> move.direction() == direction)
                .map(move -> ParcelResponse.from(move.shipment()))
                .toList();
    }

    private record Move(AgencySnapshot agency, LineDirection direction, Shipment shipment) {
    }
}
