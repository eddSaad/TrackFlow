package com.TrackFlow.tracking;

import com.TrackFlow.tracking.dtos.TrackingEventResponse;
import com.TrackFlow.tracking.entities.TrackingEvent;
import com.TrackFlow.tracking.entities.enums.ShipmentStatus;
import com.TrackFlow.tracking.exceptions.customeExcepions.TrackingNotFoundException;
import com.TrackFlow.tracking.repository.TrackingEventRepository;
import com.TrackFlow.tracking.services.TrackingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrackingServiceTest {

    @Mock
    private TrackingEventRepository repository;

    @InjectMocks
    private TrackingService service;

    private final UUID customerId = UUID.randomUUID();
    private final Instant now = Instant.now();

    @Test
    void record_insertsEventWithAllFields() {
        UUID eventId = UUID.randomUUID();

        service.record(eventId, "TF1", customerId, ShipmentStatus.CREATED, ShipmentStatus.IN_TRANSIT, now);

        ArgumentCaptor<TrackingEvent> captor = ArgumentCaptor.forClass(TrackingEvent.class);
        verify(repository).insert(captor.capture());
        TrackingEvent saved = captor.getValue();
        assertThat(saved.getEventId()).isEqualTo(eventId);
        assertThat(saved.getTrackingNumber()).isEqualTo("TF1");
        assertThat(saved.getCustomerId()).isEqualTo(customerId);
        assertThat(saved.getPreviousStatus()).isEqualTo(ShipmentStatus.CREATED);
        assertThat(saved.getNewStatus()).isEqualTo(ShipmentStatus.IN_TRANSIT);
        assertThat(saved.getOccurredAt()).isEqualTo(now);
    }

    @Test
    void record_propagatesDuplicateKeyException() {
        when(repository.insert(org.mockito.ArgumentMatchers.any(TrackingEvent.class)))
                .thenThrow(new DuplicateKeyException("dup"));

        assertThatThrownBy(() ->
                service.record(UUID.randomUUID(), "TF1", customerId, null, ShipmentStatus.CREATED, now))
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void customer_returnsMappedEventsInOrder() {
        TrackingEvent first = new TrackingEvent(UUID.randomUUID(), "TF1", customerId, null, ShipmentStatus.CREATED, now);
        TrackingEvent second = new TrackingEvent(UUID.randomUUID(), "TF1", customerId, ShipmentStatus.CREATED, ShipmentStatus.IN_TRANSIT, now.plusSeconds(10));
        when(repository.findByTrackingNumberAndCustomerIdOrderByOccurredAtAsc("TF1", customerId))
                .thenReturn(List.of(first, second));

        List<TrackingEventResponse> result =
                service.getShipmentHistorizesByTrackingNumberForCustomer("TF1", customerId);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).previousStatus()).isNull();
        assertThat(result.get(0).newStatus()).isEqualTo(ShipmentStatus.CREATED);
        assertThat(result.get(1).previousStatus()).isEqualTo(ShipmentStatus.CREATED);
        assertThat(result.get(1).newStatus()).isEqualTo(ShipmentStatus.IN_TRANSIT);
        assertThat(result.get(1).occurredAt()).isEqualTo(now.plusSeconds(10));
    }

    @Test
    void customer_emptyList_throwsNotFound() {
        when(repository.findByTrackingNumberAndCustomerIdOrderByOccurredAtAsc("TF1", customerId))
                .thenReturn(List.of());

        assertThatThrownBy(() ->
                service.getShipmentHistorizesByTrackingNumberForCustomer("TF1", customerId))
                .isInstanceOf(TrackingNotFoundException.class);
    }

    @Test
    void agent_returnsMappedEvents() {
        TrackingEvent event = new TrackingEvent(UUID.randomUUID(), "TF1", customerId, null, ShipmentStatus.CREATED, now);
        when(repository.findByTrackingNumberOrderByOccurredAtAsc("TF1")).thenReturn(List.of(event));

        List<TrackingEventResponse> result = service.getShipmentHistorizesByTrackingNumberForAgent("TF1");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).trackingNumber()).isEqualTo("TF1");
    }

    @Test
    void agent_emptyList_throwsNotFound() {
        when(repository.findByTrackingNumberOrderByOccurredAtAsc("TF1")).thenReturn(List.of());

        assertThatThrownBy(() -> service.getShipmentHistorizesByTrackingNumberForAgent("TF1"))
                .isInstanceOf(TrackingNotFoundException.class);
    }
}