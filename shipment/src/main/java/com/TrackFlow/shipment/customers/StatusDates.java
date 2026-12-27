package com.TrackFlow.shipment.customers;

import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.repositories.ShipmentStatusHistoryRepository;
import com.TrackFlow.shipment.repositories.ShipmentStatusHistoryRepository.LastChange;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** When each shipment got its status. The history has it for the old shipments too. */
@Component
@RequiredArgsConstructor
class StatusDates {

    private final ShipmentStatusHistoryRepository historyRepository;

    /** By tracking number. */
    Map<String, Instant> of(List<Shipment> shipments) {
        return historyRepository.findLastChanges(shipments).stream()
                .collect(Collectors.toMap(LastChange::getTrackingNumber, LastChange::getChangedAt));
    }
}
