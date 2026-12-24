package com.TrackFlow.shipment.transport;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.dtos.response.ArrivalResponse;
import com.TrackFlow.shipment.entities.Transport;
import com.TrackFlow.shipment.entities.TransportLine;
import com.TrackFlow.shipment.events.ShipmentOutbox;
import com.TrackFlow.shipment.exceptions.exceptons.TransportNotFoundException;
import com.TrackFlow.shipment.repositories.TransportLineRepository;
import com.TrackFlow.shipment.repositories.TransportRepository;
import com.TrackFlow.shipment.security.CurrentUser;
import com.TrackFlow.shipment.security.Dispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('DISPATCHER')")
public class ArrivalService {

    private final CurrentUser currentUser;
    private final TransportRepository transportRepository;
    private final TransportLineRepository lineRepository;
    private final TransportLines transportLines;
    private final ShipmentOutbox shipmentOutbox;
    private final DeliveryClock clock;

    @Transactional(readOnly = true)
    public List<ArrivalResponse> findArrivals() {
        List<Transport> transports = transportRepository.findArrivals(currentUser.dispatcher().cityCode());
        return transportLines.unconfirmedOf(transports).entrySet().stream()
                .map(arrival -> ArrivalResponse.from(arrival.getKey(), arrival.getValue()))
                .toList();
    }

    /** The parcels that are not confirmed become missing. They can be confirmed later, with the same transport. */
    @Transactional
    public void confirm(UUID transportId, Set<String> trackingNumbers) {
        Dispatcher dispatcher = currentUser.dispatcher();
        Transport transport = transportRepository.findWithLockById(transportId)
                .orElseThrow(() -> new TransportNotFoundException(transportId));
        if (!transport.arrivalCityCode().equals(dispatcher.cityCode())) {
            throw new AccessDeniedException("This transport does not arrive in your city");
        }
        List<TransportLine> lines = lineRepository.findUnconfirmedByTransports(List.of(transport));
        ParcelCheck.allFound(trackingNumbers, lines.stream().map(TransportLine::getShipment));

        Instant now = clock.instant();
        transport.comeBack(now);
        for (TransportLine line : lines) {
            if (trackingNumbers.contains(line.getShipment().getTrackingNumber())) {
                line.confirm(dispatcher, now);
                line.getShipment().arriveAtWarehouse(dispatcher.cityCode(), dispatcher, now)
                        .ifPresent(shipmentOutbox::addStatusChanged);
            } else {
                line.markMissing(now);
            }
        }
        log.info("Transport {} is back: {} parcels confirmed, {} missing",
                transportId, trackingNumbers.size(), lines.size() - trackingNumbers.size());
    }
}
