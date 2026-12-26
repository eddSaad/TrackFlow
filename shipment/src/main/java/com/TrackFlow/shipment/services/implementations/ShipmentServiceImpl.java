package com.TrackFlow.shipment.services.implementations;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.dtos.clients.CustomerResponse;
import com.TrackFlow.shipment.dtos.requests.CreateShipmentRequest;
import com.TrackFlow.shipment.dtos.requests.QuoteRequest;
import com.TrackFlow.shipment.dtos.response.AgentShipmentResponse;
import com.TrackFlow.shipment.dtos.response.CustomerShipmentResponse;
import com.TrackFlow.shipment.dtos.response.QuoteResponse;
import com.TrackFlow.shipment.entities.DeliveryTry;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.exceptions.exceptons.InvalidShipmentException;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentConflictException;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentNotFoundException;
import com.TrackFlow.shipment.exceptions.exceptons.WrongAmountException;
import com.TrackFlow.shipment.pricing.PricingProperties;
import com.TrackFlow.shipment.repositories.DeliveryTryRepository;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import com.TrackFlow.shipment.security.Agent;
import com.TrackFlow.shipment.security.CurrentUser;
import com.TrackFlow.shipment.services.implementations.ShipmentQuoter.Quote;
import com.TrackFlow.shipment.services.interfaces.ShipmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipmentServiceImpl implements ShipmentService {

    private static final int MAX_CREATION_TRIES = 3;

    private final CurrentUser currentUser;
    private final ShipmentQuoter shipmentQuoter;
    private final CustomerResolver customerResolver;
    private final ShipmentFactory shipmentFactory;
    private final ShipmentWriter shipmentWriter;
    private final ShipmentRepository shipmentRepository;
    private final DeliveryTryRepository deliveryTryRepository;
    private final PricingProperties pricingProperties;
    private final DeliveryClock clock;

    @Override
    @PreAuthorize("hasRole('AGENT')")
    public QuoteResponse quote(QuoteRequest request) {
        Agent agent = currentUser.agentWithAgency();
        Quote quote = shipmentQuoter.quote(
                agent.agencyId(), request.destinationAgencyId(), request.deliveryMode(), request.weightKg());
        return new QuoteResponse(quote.route().distanceKm(), quote.price(), quote.expectedDeliveryDate());
    }

    @Override
    @PreAuthorize("hasRole('AGENT')")
    public CreationResult create(CreateShipmentRequest request) {
        Agent agent = currentUser.agentWithAgency();
        return findFirstResult(request.requestId(), agent)
                .orElseGet(() -> createNew(request, agent));
    }

    @Override
    @PreAuthorize("hasRole('AGENT')")
    public AgentShipmentResponse getForAgent(String trackingNumber) {
        Shipment shipment = shipmentRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new ShipmentNotFoundException(trackingNumber));
        return toResponse(shipment, currentUser.agent());
    }

    @Override
    @PreAuthorize("hasRole('AGENT')")
    public AgentShipmentResponse cancel(String trackingNumber, BigDecimal refund) {
        Agent agent = currentUser.agentWithAgency();
        return toResponse(shipmentWriter.cancel(trackingNumber, refund, agent), agent);
    }

    @Override
    @PreAuthorize("hasRole('AGENT')")
    public AgentShipmentResponse handOver(String trackingNumber) {
        Agent agent = currentUser.agentWithAgency();
        return toResponse(shipmentWriter.handOver(trackingNumber, agent), agent);
    }

    @Override
    @PreAuthorize("hasRole('AGENT')")
    public AgentShipmentResponse sendBack(String trackingNumber) {
        Agent agent = currentUser.agentWithAgency();
        return toResponse(shipmentWriter.sendBack(trackingNumber, agent), agent);
    }

    @Override
    @PreAuthorize("hasRole('AGENT')")
    public AgentShipmentResponse giveBack(String trackingNumber, BigDecimal amount) {
        Agent agent = currentUser.agentWithAgency();
        return toResponse(shipmentWriter.giveBack(trackingNumber, amount, agent), agent);
    }

    @Override
    @PreAuthorize("hasRole('CUSTOMER')")
    public CustomerShipmentResponse getForCustomer(String trackingNumber) {
        return shipmentRepository.findByTrackingNumberAndCustomerId(trackingNumber, currentUser.customerId())
                .map(CustomerShipmentResponse::from)
                .orElseThrow(() -> new ShipmentNotFoundException(trackingNumber));
    }

    /**
     * The network rules and the amount come before the identity service, so that a refused shipment
     * never creates a customer.
     */
    private CreationResult createNew(CreateShipmentRequest request, Agent agent) {
        checkStreetAddress(request);
        Quote quote = shipmentQuoter.quote(
                agent.agencyId(), request.destinationAgencyId(), request.deliveryMode(), request.weightKg());
        WrongAmountException.throwIfDifferent(request.cashReceived(), quote.price().total());
        CustomerResponse sender = customerResolver.resolve(request.sender());
        return save(request, quote, sender, agent);
    }

    private CreationResult save(CreateShipmentRequest request, Quote quote, CustomerResponse sender, Agent agent) {
        for (int tryNumber = 1; ; tryNumber++) {
            Shipment shipment = shipmentFactory.build(request, quote, sender, agent);
            try {
                Shipment saved = shipmentWriter.create(shipment, agent);
                log.info("Shipment created: {}", saved.getTrackingNumber());
                return new CreationResult(toResponse(saved, agent), true);
            } catch (DataIntegrityViolationException e) {
                // A simultaneous identical request was saved first
                Optional<CreationResult> firstResult = findFirstResult(request.requestId(), agent);
                if (firstResult.isPresent()) {
                    return firstResult.get();
                }
                if (tryNumber == MAX_CREATION_TRIES || !shipmentRepository.existsById(shipment.getTrackingNumber())) {
                    throw e;
                }
                log.warn("Tracking number already used: {}, trying a new one", shipment.getTrackingNumber());
            }
        }
    }

    private Optional<CreationResult> findFirstResult(UUID requestId, Agent agent) {
        return shipmentRepository.findByRequestId(requestId).map(shipment -> {
            if (!shipment.getCreatedById().equals(agent.id())) {
                throw new ShipmentConflictException("This requestId was already used by another agent");
            }
            log.info("Request already received, first shipment returned: {}", shipment.getTrackingNumber());
            return new CreationResult(toResponse(shipment, agent), false);
        });
    }

    private AgentShipmentResponse toResponse(Shipment shipment, Agent agent) {
        List<DeliveryTry> tries = deliveryTryRepository
                .findByShipmentTrackingNumberAndTakenAtIsNotNullOrderByTakenAt(shipment.getTrackingNumber());
        return AgentShipmentResponse.from(
                shipment, tries, agent, clock.today(), pricingProperties.warehouseCancelFee());
    }

    private void checkStreetAddress(CreateShipmentRequest request) {
        boolean home = request.deliveryMode() == DeliveryMode.HOME;
        if (home && request.streetAddress() == null) {
            throw new InvalidShipmentException("streetAddress is required when the delivery mode is HOME");
        }
        if (!home && request.streetAddress() != null) {
            throw new InvalidShipmentException("streetAddress is not allowed when the delivery mode is AGENCY");
        }
    }
}
