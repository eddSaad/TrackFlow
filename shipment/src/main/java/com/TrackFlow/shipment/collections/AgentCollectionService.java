package com.TrackFlow.shipment.collections;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.dtos.clients.CustomerResponse;
import com.TrackFlow.shipment.dtos.entitiesDTO.CustomerDTO;
import com.TrackFlow.shipment.dtos.requests.CreateCollectionRequest;
import com.TrackFlow.shipment.dtos.requests.PlanVisitRequest;
import com.TrackFlow.shipment.dtos.response.AgencyCollectionsResponse;
import com.TrackFlow.shipment.dtos.response.CollectionResponse;
import com.TrackFlow.shipment.entities.CollectionRequest;
import com.TrackFlow.shipment.entities.Sender;
import com.TrackFlow.shipment.entities.enums.CollectionState;
import com.TrackFlow.shipment.exceptions.exceptons.CollectionNotFoundException;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentConflictException;
import com.TrackFlow.shipment.repositories.CollectionRequestRepository;
import com.TrackFlow.shipment.security.Agent;
import com.TrackFlow.shipment.security.CurrentUser;
import com.TrackFlow.shipment.services.implementations.CustomerResolver;
import com.TrackFlow.shipment.services.implementations.DeliveryAddressCheck;
import com.TrackFlow.shipment.services.implementations.RouteResolver.Route;
import com.TrackFlow.shipment.services.implementations.ShipmentQuoter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/** The collection requests of the agency of the logged-in agent. He never sees those of another agency. */
@Slf4j
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('AGENT')")
public class AgentCollectionService {

    private final CurrentUser currentUser;
    private final VisitCalendar visitCalendar;
    private final ShipmentQuoter shipmentQuoter;
    private final CustomerResolver customerResolver;
    private final CollectionRequestRepository collectionRepository;
    private final DeliveryClock clock;

    /** No transaction, because the other services are called here. */
    public RecordResult create(CreateCollectionRequest request) {
        Agent agent = currentUser.agentWithAgency();
        return findFirstResult(request.requestId(), agent)
                .orElseGet(() -> createNew(request, agent));
    }

    @Transactional(readOnly = true)
    public AgencyCollectionsResponse findAll() {
        List<CollectionRequest> requests = collectionRepository.findOfAgency(
                currentUser.agentWithAgency().agencyId(), clock.startOfToday());
        return new AgencyCollectionsResponse(
                select(requests, request -> request.getState() == CollectionState.PLANNED, CollectionRequest.BY_VISIT),
                select(requests, request -> request.getState() == CollectionState.TO_CALL_AGAIN,
                        CollectionRequest.BY_VISIT),
                select(requests, CollectionRequest::isFinished,
                        Comparator.comparing(CollectionRequest::getFinishedAt).reversed()));
    }

    @Transactional
    public CollectionResponse planVisit(UUID id, PlanVisitRequest visit) {
        CollectionRequest request = find(id);
        visitCalendar.check(visit.visitDay(), visit.halfDay());
        request.planVisit(visit.visitDay(), visit.halfDay());
        log.info("New visit planned for the collection {}", id);
        return CollectionResponse.from(request);
    }

    @Transactional
    public CollectionResponse cancel(UUID id) {
        CollectionRequest request = find(id);
        request.cancel(clock.instant());
        log.info("Collection {} canceled by the sender", id);
        return CollectionResponse.from(request);
    }

    /** The identity service comes last, so that a refused request never creates a customer. */
    private RecordResult createNew(CreateCollectionRequest request, Agent agent) {
        visitCalendar.check(request.visitDay(), request.halfDay());
        DeliveryAddressCheck.check(request.deliveryMode(), request.streetAddress());
        Route route = shipmentQuoter.checkRoute(
                agent.agencyId(), request.destinationAgencyId(), request.deliveryMode());
        Sender sender = toSender(request.sender(), customerResolver.resolve(request.sender()));
        try {
            CollectionRequest saved = collectionRepository.save(build(request, route, sender, agent));
            log.info("Collection recorded: {}", saved.getId());
            return new RecordResult(CollectionResponse.from(saved), true);
        } catch (DataIntegrityViolationException e) {
            // A simultaneous identical request was saved first
            return findFirstResult(request.requestId(), agent).orElseThrow(() -> e);
        }
    }

    private CollectionRequest build(CreateCollectionRequest request, Route route, Sender sender, Agent agent) {
        return CollectionRequest.builder()
                .requestId(request.requestId())
                .createdAt(clock.instant())
                .recordedById(agent.id())
                .recordedByName(agent.name())
                .origin(route.origin())
                .sender(sender)
                .collectionAddress(request.collectionAddress())
                .recipient(request.recipient().toRecipient())
                .destination(route.destination())
                .deliveryMode(request.deliveryMode())
                .streetAddress(request.streetAddress())
                .visitDay(request.visitDay())
                .halfDay(request.halfDay())
                .moreThan20Kg(request.moreThan20Kg())
                .state(CollectionState.PLANNED)
                .build();
    }

    /** The ID number is written as in the identity service: without spaces around it, and in capitals. */
    private static Sender toSender(CustomerDTO request, CustomerResponse customer) {
        return new Sender(customer.customerId(), customer.firstName() + " " + customer.lastName(),
                customer.phone(), customer.email(),
                request.idType(), request.idNumber().trim().toUpperCase(Locale.ROOT));
    }

    private Optional<RecordResult> findFirstResult(UUID requestId, Agent agent) {
        return collectionRepository.findByRequestId(requestId).map(request -> {
            if (!request.getRecordedById().equals(agent.id())) {
                throw new ShipmentConflictException("This requestId was already used by another agent");
            }
            log.info("Request already received, first collection returned: {}", request.getId());
            return new RecordResult(CollectionResponse.from(request), false);
        });
    }

    private CollectionRequest find(UUID id) {
        return collectionRepository.findByIdAndOriginAgencyId(id, currentUser.agentWithAgency().agencyId())
                .orElseThrow(() -> new CollectionNotFoundException(id));
    }

    private static List<CollectionResponse> select(List<CollectionRequest> requests,
                                                   Predicate<CollectionRequest> filter,
                                                   Comparator<CollectionRequest> order) {
        return requests.stream().filter(filter).sorted(order).map(CollectionResponse::from).toList();
    }

    /** isNew is false when the same request was already received. */
    public record RecordResult(CollectionResponse collection, boolean isNew) {
    }
}
