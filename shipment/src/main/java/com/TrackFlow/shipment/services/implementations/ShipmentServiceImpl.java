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
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentConflictException;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentNotFoundException;
import com.TrackFlow.shipment.exceptions.exceptons.WrongAmountException;
import com.TrackFlow.shipment.pricing.PricingProperties;
import com.TrackFlow.shipment.repositories.DeliveryTryRepository;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import com.TrackFlow.shipment.security.Agent;
import com.TrackFlow.shipment.security.CurrentUser;
import com.TrackFlow.shipment.services.implementations.NewShipmentSaver.SavedShipment;
import com.TrackFlow.shipment.services.implementations.ShipmentQuoter.Quote;
import com.TrackFlow.shipment.services.interfaces.ShipmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

    private final CurrentUser currentUser;
    private final ShipmentQuoter shipmentQuoter;
    private final CustomerResolver customerResolver;
    private final ShipmentFactory shipmentFactory;
    private final ShipmentWriter shipmentWriter;
    private final NewShipmentSaver newShipmentSaver;
    private final ShipmentRepository shipmentRepository;
    private final DeliveryTryRepository deliveryTryRepository;
    private final PricingProperties pricingProperties;
    private final DeliveryClock clock;

    @Override
    @PreAuthorize("hasRole('AGENT')")
    public QuoteResponse quote(QuoteRequest request) {
        Agent agent = currentUser.agentWithAgency();
        Quote quote = shipmentQuoter.quote(
                agent.agencyId(), request.destinationAgencyId(), request.deliveryMode(), request.weightKg(),
                request.collectedAtHome());
        return QuoteResponse.from(quote);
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
        DeliveryAddressCheck.check(request.deliveryMode(), request.streetAddress());
        Quote quote = shipmentQuoter.quote(
                agent.agencyId(), request.destinationAgencyId(), request.deliveryMode(), request.weightKg(), false);
        WrongAmountException.throwIfDifferent(request.cashReceived(), quote.price().total());
        CustomerResponse sender = customerResolver.resolve(request.sender());
        return save(request, quote, sender, agent);
    }

    private CreationResult save(CreateShipmentRequest request, Quote quote, CustomerResponse sender, Agent agent) {
        SavedShipment saved = newShipmentSaver.save(
                () -> shipmentFactory.build(request, quote, sender, agent),
                shipment -> shipmentWriter.create(shipment, agent));
        return saved.isNew()
                ? new CreationResult(toResponse(saved.shipment(), agent), true)
                : toFirstResult(saved.shipment(), agent);
    }

    private Optional<CreationResult> findFirstResult(UUID requestId, Agent agent) {
        return shipmentRepository.findByRequestId(requestId).map(shipment -> toFirstResult(shipment, agent));
    }

    private CreationResult toFirstResult(Shipment shipment, Agent agent) {
        if (!shipment.getCreatedById().equals(agent.id())) {
            throw new ShipmentConflictException("This requestId was already used by another agent");
        }
        log.info("Request already received, first shipment returned: {}", shipment.getTrackingNumber());
        return new CreationResult(toResponse(shipment, agent), false);
    }

    private AgentShipmentResponse toResponse(Shipment shipment, Agent agent) {
        List<DeliveryTry> tries = deliveryTryRepository
                .findByShipmentTrackingNumberAndTakenAtIsNotNullOrderByTakenAt(shipment.getTrackingNumber());
        return AgentShipmentResponse.from(
                shipment, tries, agent, clock.today(), pricingProperties.warehouseCancelFee());
    }
}
