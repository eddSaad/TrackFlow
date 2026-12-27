package com.TrackFlow.tracking;

import com.TrackFlow.tracking.dtos.AgentTrackingEventResponse;
import com.TrackFlow.tracking.dtos.CustomerTrackingEventResponse;
import com.TrackFlow.tracking.entities.TrackingEvent;
import com.TrackFlow.tracking.entities.enums.FailureReason;
import com.TrackFlow.tracking.entities.enums.PlaceType;
import com.TrackFlow.tracking.entities.enums.ShipmentStatus;
import com.TrackFlow.tracking.exceptions.customeExcepions.TrackingNotFoundException;
import com.TrackFlow.tracking.repository.TrackingEventRepository;
import com.TrackFlow.tracking.services.TrackingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

    private final TrackingEvent received = event(null, ShipmentStatus.RECEIVED_AT_AGENCY, now);
    private final TrackingEvent canceled =
            event(ShipmentStatus.RECEIVED_AT_AGENCY, ShipmentStatus.CANCELED, now.plusSeconds(10));

    @Test
    void record_insertsTheEvent() {
        service.record(received);

        verify(repository).insert(received);
    }

    @Test
    void record_propagatesDuplicateKeyException() {
        when(repository.insert(received)).thenThrow(new DuplicateKeyException("dup"));

        assertThatThrownBy(() -> service.record(received)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void customer_returnsMappedEventsInOrder_withTheAgency() {
        when(repository.findByTrackingNumberAndCustomerIdOrderByOccurredAtAsc("TF1", customerId))
                .thenReturn(List.of(received, canceled));

        assertThat(service.getShipmentHistorizesByTrackingNumberForCustomer("TF1", customerId)).containsExactly(
                new CustomerTrackingEventResponse(
                        null, ShipmentStatus.RECEIVED_AT_AGENCY, PlaceType.AGENCY, "Agence Guéliz", "MAR", now, null),
                new CustomerTrackingEventResponse(
                        ShipmentStatus.RECEIVED_AT_AGENCY, ShipmentStatus.CANCELED,
                        PlaceType.AGENCY, "Agence Guéliz", "MAR", now.plusSeconds(10), null));
    }

    @Test
    void placeOnTheRoad_hasNoName_andIsShownToBoth() {
        TrackingEvent inTransit = new TrackingEvent(UUID.randomUUID(), "TF1", customerId,
                ShipmentStatus.AT_ORIGIN_WAREHOUSE, ShipmentStatus.IN_TRANSIT,
                PlaceType.ROAD, null, "CAS", "Driss Dispatcher", now, null);
        when(repository.findByTrackingNumberAndCustomerIdOrderByOccurredAtAsc("TF1", customerId))
                .thenReturn(List.of(inTransit));
        when(repository.findByTrackingNumberOrderByOccurredAtAsc("TF1")).thenReturn(List.of(inTransit));

        assertThat(service.getShipmentHistorizesByTrackingNumberForCustomer("TF1", customerId)).containsExactly(
                new CustomerTrackingEventResponse(ShipmentStatus.AT_ORIGIN_WAREHOUSE, ShipmentStatus.IN_TRANSIT,
                        PlaceType.ROAD, null, "CAS", now, null));
        assertThat(service.getShipmentHistorizesByTrackingNumberForAgent("TF1")).containsExactly(
                new AgentTrackingEventResponse(ShipmentStatus.AT_ORIGIN_WAREHOUSE, ShipmentStatus.IN_TRANSIT,
                        PlaceType.ROAD, null, "CAS", "Driss Dispatcher", now, null));
    }

    @Test
    void failedHomeDelivery_showsItsReasonToBoth_andTheDriverOnlyToTheAgent() {
        TrackingEvent failed = new TrackingEvent(UUID.randomUUID(), "TF1", customerId,
                ShipmentStatus.OUT_FOR_DELIVERY, ShipmentStatus.DELIVERY_FAILED,
                PlaceType.HOME, null, "CAS", "Mounir Motorbike", now, FailureReason.ABSENT);
        when(repository.findByTrackingNumberAndCustomerIdOrderByOccurredAtAsc("TF1", customerId))
                .thenReturn(List.of(failed));
        when(repository.findByTrackingNumberOrderByOccurredAtAsc("TF1")).thenReturn(List.of(failed));

        assertThat(service.getShipmentHistorizesByTrackingNumberForCustomer("TF1", customerId)).containsExactly(
                new CustomerTrackingEventResponse(ShipmentStatus.OUT_FOR_DELIVERY, ShipmentStatus.DELIVERY_FAILED,
                        PlaceType.HOME, null, "CAS", now, FailureReason.ABSENT));
        assertThat(service.getShipmentHistorizesByTrackingNumberForAgent("TF1")).containsExactly(
                new AgentTrackingEventResponse(ShipmentStatus.OUT_FOR_DELIVERY, ShipmentStatus.DELIVERY_FAILED,
                        PlaceType.HOME, null, "CAS", "Mounir Motorbike", now, FailureReason.ABSENT));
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
    void agent_returnsMappedEvents_withTheAgencyAndTheEmployee() {
        when(repository.findByTrackingNumberOrderByOccurredAtAsc("TF1")).thenReturn(List.of(received, canceled));

        assertThat(service.getShipmentHistorizesByTrackingNumberForAgent("TF1")).containsExactly(
                new AgentTrackingEventResponse(
                        null, ShipmentStatus.RECEIVED_AT_AGENCY, PlaceType.AGENCY, "Agence Guéliz", "MAR", "Sara Agent", now, null),
                new AgentTrackingEventResponse(ShipmentStatus.RECEIVED_AT_AGENCY, ShipmentStatus.CANCELED,
                        PlaceType.AGENCY, "Agence Guéliz", "MAR", "Sara Agent", now.plusSeconds(10), null));
    }

    @Test
    void agent_emptyList_throwsNotFound() {
        when(repository.findByTrackingNumberOrderByOccurredAtAsc("TF1")).thenReturn(List.of());

        assertThatThrownBy(() -> service.getShipmentHistorizesByTrackingNumberForAgent("TF1"))
                .isInstanceOf(TrackingNotFoundException.class);
    }

    private TrackingEvent event(ShipmentStatus previousStatus, ShipmentStatus newStatus, Instant occurredAt) {
        return new TrackingEvent(UUID.randomUUID(), "TF1", customerId, previousStatus, newStatus,
                PlaceType.AGENCY, "Agence Guéliz", "MAR", "Sara Agent", occurredAt, null);
    }
}
