package com.TrackFlow.tracking.services;

import com.TrackFlow.tracking.dtos.AgentTrackingEventResponse;
import com.TrackFlow.tracking.dtos.CustomerTrackingEventResponse;
import com.TrackFlow.tracking.entities.TrackingEvent;
import com.TrackFlow.tracking.exceptions.customeExcepions.TrackingNotFoundException;
import com.TrackFlow.tracking.repository.TrackingEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class TrackingService {

    private final TrackingEventRepository trackingEventRepository;

    public void record(TrackingEvent event) {
        trackingEventRepository.insert(event);
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    public List<CustomerTrackingEventResponse> getShipmentHistorizesByTrackingNumberForCustomer(
            String trackingNumber, UUID customerId) {
        return toResponses(trackingNumber,
                trackingEventRepository.findByTrackingNumberAndCustomerIdOrderByOccurredAtAsc(trackingNumber, customerId),
                CustomerTrackingEventResponse::from);
    }

    @PreAuthorize("hasRole('AGENT')")
    public List<AgentTrackingEventResponse> getShipmentHistorizesByTrackingNumberForAgent(String trackingNumber) {
        return toResponses(trackingNumber,
                trackingEventRepository.findByTrackingNumberOrderByOccurredAtAsc(trackingNumber),
                AgentTrackingEventResponse::from);
    }

    private <T> List<T> toResponses(String trackingNumber, List<TrackingEvent> events,
                                    Function<TrackingEvent, T> toResponse) {
        if (events.isEmpty()) {
            throw new TrackingNotFoundException("Tracking not found for tracking number: " + trackingNumber);
        }
        return events.stream().map(toResponse).toList();
    }
}
