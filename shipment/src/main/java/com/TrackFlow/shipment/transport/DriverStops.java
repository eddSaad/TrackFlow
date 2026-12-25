package com.TrackFlow.shipment.transport;

import com.TrackFlow.shipment.dtos.response.DriverTransportResponse.Stop;
import com.TrackFlow.shipment.dtos.response.ParcelResponse;
import com.TrackFlow.shipment.entities.AgencySnapshot;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.TransportLine;
import com.TrackFlow.shipment.entities.enums.LineDirection;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The work of a round at each agency. */
final class DriverStops {

    private DriverStops() {
    }

    /** @param waiting the parcels that the agencies can still give to the round */
    static List<Stop> of(List<TransportLine> lines, List<Shipment> waiting) {
        Map<UUID, AgencySnapshot> agencies = Stream.concat(
                        lines.stream().map(TransportLine::getAgency), waiting.stream().map(Shipment::currentAgency))
                .collect(Collectors.toMap(AgencySnapshot::agencyId, Function.identity(), (first, same) -> first));
        return agencies.values().stream()
                .sorted(Comparator.comparing(AgencySnapshot::agencyName))
                .map(agency -> toStop(agency, lines, waiting))
                .toList();
    }

    private static Stop toStop(AgencySnapshot agency, List<TransportLine> lines, List<Shipment> waiting) {
        List<TransportLine> here = lines.stream()
                .filter(line -> line.getAgency().agencyId().equals(agency.agencyId()))
                .toList();
        return new Stop(agency.agencyId(), agency.agencyName(),
                parcels(here, line -> line.getDirection() == LineDirection.TO_AGENCY && line.getConfirmedAt() == null),
                parcels(here, line -> line.getDirection() == LineDirection.TO_AGENCY && line.getConfirmedAt() != null),
                waiting.stream()
                        .filter(parcel -> parcel.getLocation().isAgency(agency.agencyId()))
                        .map(ParcelResponse::from)
                        .toList(),
                parcels(here, line -> line.getDirection() == LineDirection.FROM_AGENCY));
    }

    private static List<ParcelResponse> parcels(List<TransportLine> lines, Predicate<TransportLine> filter) {
        return lines.stream().filter(filter).map(line -> ParcelResponse.from(line.getShipment())).toList();
    }
}
