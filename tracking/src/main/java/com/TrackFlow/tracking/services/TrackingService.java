package com.TrackFlow.tracking.services;

import com.TrackFlow.tracking.dtos.TrackingEventResponse;
import com.TrackFlow.tracking.entities.TrackingEvent;
import com.TrackFlow.tracking.entities.enums.ShipmentStatus;
import com.TrackFlow.tracking.exceptions.customeExcepions.TrackingNotFoundException;
import com.TrackFlow.tracking.repository.TrackingEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TrackingService {

    private final TrackingEventRepository trackingEventRepository;

    public void record(UUID eventId, String trackingNumber, UUID customerId,
                       ShipmentStatus previousStatus, ShipmentStatus newStatus, Instant occurredAt) {
        trackingEventRepository.insert(
                new TrackingEvent(eventId, trackingNumber, customerId, previousStatus, newStatus, occurredAt));
    }


    @PreAuthorize("hasRole('CUSTOMER')")
    public List<TrackingEventResponse> getShipmentHistorizesByTrackingNumberForCustomer(String trackingNumber, UUID customerId){
        List<TrackingEvent> events = trackingEventRepository
                .findByTrackingNumberAndCustomerIdOrderByOccurredAtAsc(trackingNumber, customerId);
        if (events.isEmpty()) {
            throw new TrackingNotFoundException("Tracking not found for tracking number: " + trackingNumber);
        }
        return events.stream().map(this::toResponse).toList();
    }

    @PreAuthorize("hasRole('AGENT')")
    public List<TrackingEventResponse> getShipmentHistorizesByTrackingNumberForAgent(String trackingNumber) {
        List<TrackingEvent> events = trackingEventRepository
                .findByTrackingNumberOrderByOccurredAtAsc(trackingNumber);
        if (events.isEmpty()) {
            throw new TrackingNotFoundException("Tracking not found for tracking number: " + trackingNumber);
        }
        return events.stream().map(this::toResponse).toList();
    }

    private TrackingEventResponse toResponse(TrackingEvent event) {
        return new TrackingEventResponse(
                event.getTrackingNumber(),
                event.getPreviousStatus(),
                event.getNewStatus(),
                event.getOccurredAt()
        );
    }
}