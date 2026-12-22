package com.TrackFlow.shipment.services.implementations;

import com.TrackFlow.shipment.dtos.requests.CreateShipmentRequest;
import com.TrackFlow.shipment.dtos.requests.UpdateStatusRequest;
import com.TrackFlow.shipment.dtos.response.CustomerResponse;
import com.TrackFlow.shipment.dtos.response.ShipmentResponse;
import com.TrackFlow.shipment.entities.OutboxEvent;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.ShipmentStatusHistory;
import com.TrackFlow.shipment.entities.enums.ShipmentStatus;
import com.TrackFlow.shipment.events.ShipmentCreatedEvent;
import com.TrackFlow.shipment.events.ShipmentStatusChangedEvent;
import com.TrackFlow.shipment.exceptions.exceptons.InvalidStatusTransitionException;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentNotFoundException;
import com.TrackFlow.shipment.repositories.OutboxEventRepository;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import com.TrackFlow.shipment.services.interfaces.ShipmentService;
import com.TrackFlow.shipment.clients.IdentityClient;
import com.TrackFlow.shipment.services.interfaces.TrackingNumberGenerator;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
@Slf4j
@AllArgsConstructor
public class ShipmentServiceImpl implements ShipmentService {
    private final ShipmentRepository shipmentRepository;
    private final TrackingNumberGenerator trackingNumberGenerator;
    private final IdentityClient identityClient;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(rollbackFor = JsonProcessingException.class)
    @Retryable(
            retryFor = FeignException.ServiceUnavailable.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 2000)
    )
    @PreAuthorize("hasRole('AGENT')")
    public ShipmentResponse addShipment(CreateShipmentRequest request){
        log.info("Creating shipment");

        Shipment shipment = new Shipment();
        shipment.setTrackingNumber(trackingNumberGenerator.generate());
        shipment.setOriginAddress(request.originAddress());
        shipment.setDestinationAddress(request.destinationAddress());
        shipment.setPickupDate(request.pickupDate());
        shipment.setWeightKg(BigDecimal.valueOf(request.weightKg()));

        log.debug("Calling identity service to resolve customer");
        CustomerResponse customerResponse = identityClient.getCustomerIdByIdNumber(request.customerDTO());
        shipment.setCustomerId(customerResponse.customerId());

        ShipmentStatusHistory shipmentStatusHistory = createShipmentStatusHistory(shipment, null);
        shipment.getShipmentStatusHistories().add(shipmentStatusHistory);
        Shipment saved = shipmentRepository.save(shipment);

        saveOutbox(saved.getTrackingNumber(), "SHIPMENT_CREATED", shipmentCreatedEvent(saved));

        log.info("Shipment created: {}", saved.getTrackingNumber());
        return toShipmentResponse(saved);
    }

    @Override
    @PreAuthorize("hasRole('CUSTOMER')")
    public ShipmentResponse getShipmentByTrackingNumberForClient(String trackingNumber) {
        log.info("Customer fetching shipment: {}", trackingNumber);
        UUID customerId = currentCustomerId();
        Shipment shipment = shipmentRepository.findByTrackingNumberAndCustomerId(trackingNumber, customerId)
                .orElseThrow(() -> {
                    log.warn("Shipment not found for customer: {}", trackingNumber);
                    return new ShipmentNotFoundException("Shipment not found with tracking number: " + trackingNumber);
                });
        return toShipmentResponse(shipment);
    }

    @Override
    @PreAuthorize("hasRole('AGENT')")
    public ShipmentResponse getShipmentByTrackingNumberForAgent(String trackingNumber) {
        log.info("Agent fetching shipment: {}", trackingNumber);
        Shipment shipment = shipmentRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> {
                    log.warn("Shipment not found: {}", trackingNumber);
                    return new ShipmentNotFoundException("Shipment not found with tracking number: " + trackingNumber);
                });
        return toShipmentResponse(shipment);
    }

    @Override
    @Transactional(rollbackFor = JsonProcessingException.class)
    @PreAuthorize("hasRole('AGENT')")
    public ShipmentResponse updateShipmentStatus(UpdateStatusRequest request) {
        log.info("Updating status of shipment: {}", request.trackingNumber());

        Shipment shipment = shipmentRepository.findByTrackingNumber(request.trackingNumber())
                .orElseThrow(() -> {
                    log.warn("Shipment not found: {}", request.trackingNumber());
                    return new ShipmentNotFoundException("Shipment not found with tracking number: " + request.trackingNumber());
                });

        ShipmentStatus currentStatus = shipment.getStatus();
        ShipmentStatus nextStatus = request.status();
        if (!currentStatus.canTransitionTo(nextStatus)) {
            log.warn("Invalid status transition for {}: {} -> {}", shipment.getTrackingNumber(), currentStatus, nextStatus);
            throw new InvalidStatusTransitionException(
                    "Invalid status transition: " + currentStatus + " -> " + nextStatus
            );
        }

        shipment.setStatus(nextStatus);
        ShipmentStatusHistory shipmentStatusHistory = createShipmentStatusHistory(shipment, currentStatus);
        shipment.getShipmentStatusHistories().add(shipmentStatusHistory);

        saveOutbox(
                shipment.getTrackingNumber(),
                "SHIPMENT_STATUS_CHANGED",
                shipmentStatusChangedEvent(shipment.getTrackingNumber(), shipment.getCustomerId(), currentStatus, nextStatus)
        );

        log.info("Shipment {} status changed: {} -> {}", shipment.getTrackingNumber(), currentStatus, nextStatus);
        return toShipmentResponse(shipment);
    }

    private void saveOutbox(String aggregateId, String eventType, Object event) {
        OutboxEvent outbox = new OutboxEvent();
        outbox.setAggregateType("Shipment");
        outbox.setAggregateId(aggregateId);
        outbox.setEventType(eventType);
        try {
            outbox.setPayload(objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize outbox event " + eventType, e);
        }
        outboxEventRepository.save(outbox);
        log.debug("Outbox event saved: {} for {}", eventType, aggregateId);
    }

    private ShipmentResponse toShipmentResponse(Shipment shipment) {
        return new ShipmentResponse(
                shipment.getTrackingNumber(),
                shipment.getOriginAddress(),
                shipment.getDestinationAddress(),
                shipment.getPickupDate(),
                shipment.getEstimatedDeliveryDate(),
                shipment.getStatus(),
                shipment.getWeightKg(),
                shipment.getCreatedAt(),
                shipment.getUpdatedAt(),
                shipment.getCustomerId()
        );
    }

    private ShipmentStatusHistory createShipmentStatusHistory(Shipment shipment, ShipmentStatus from) {
        ShipmentStatusHistory shipmentStatusHistory = new ShipmentStatusHistory();
        shipmentStatusHistory.setFromStatus(from);
        shipmentStatusHistory.setShipment(shipment);
        shipmentStatusHistory.setToStatus(shipment.getStatus());
        return shipmentStatusHistory;
    }

    private UUID currentCustomerId() {
        Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        String claim = jwt.getClaimAsString("customerId");
        if (claim == null) {
            log.warn("Missing customerId claim in JWT");
            throw new AccessDeniedException("Missing customerId claim");
        }
        return UUID.fromString(claim);
    }

    private ShipmentCreatedEvent shipmentCreatedEvent(Shipment shipment) {
        return new ShipmentCreatedEvent(
                UUID.randomUUID(),
                shipment.getTrackingNumber(),
                shipment.getCustomerId(),
                shipment.getOriginAddress(),
                shipment.getDestinationAddress(),
                shipment.getPickupDate(),
                shipment.getWeightKg(),
                shipment.getStatus(),
                Instant.now()
        );
    }

    private ShipmentStatusChangedEvent shipmentStatusChangedEvent(
            String trackingNumber,
            UUID customerId,
            ShipmentStatus previousStatus,
            ShipmentStatus newStatus
    ) {
        return new ShipmentStatusChangedEvent(
                UUID.randomUUID(),
                trackingNumber,
                customerId,
                previousStatus,
                newStatus,
                Instant.now()
        );
    }
}