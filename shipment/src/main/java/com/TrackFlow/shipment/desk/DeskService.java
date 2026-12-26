package com.TrackFlow.shipment.desk;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.delivery.DeliveryProperties;
import com.TrackFlow.shipment.dtos.response.DeskParcelResponse;
import com.TrackFlow.shipment.dtos.response.DeskResponse.Arriving;
import com.TrackFlow.shipment.dtos.response.DeskResponse.GiveBack;
import com.TrackFlow.shipment.dtos.response.DeskResponse.Ready;
import com.TrackFlow.shipment.dtos.response.DeskResponse.Round;
import com.TrackFlow.shipment.dtos.response.DeskResponse;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.Transport;
import com.TrackFlow.shipment.entities.TransportLine;
import com.TrackFlow.shipment.entities.enums.LineDirection;
import com.TrackFlow.shipment.entities.enums.NextStepType;
import com.TrackFlow.shipment.entities.enums.TransportType;
import com.TrackFlow.shipment.events.ShipmentOutbox;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentConflictException;
import com.TrackFlow.shipment.exceptions.exceptons.TransportNotFoundException;
import com.TrackFlow.shipment.repositories.RecipientCallRepository.CallCount;
import com.TrackFlow.shipment.repositories.RecipientCallRepository;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import com.TrackFlow.shipment.repositories.TransportLineRepository;
import com.TrackFlow.shipment.repositories.TransportRepository;
import com.TrackFlow.shipment.security.Agent;
import com.TrackFlow.shipment.security.CurrentUser;
import com.TrackFlow.shipment.transport.ParcelCheck;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** The work of the agency of the logged-in agent. */
@Slf4j
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('AGENT')")
public class DeskService {

    private final CurrentUser currentUser;
    private final ShipmentRepository shipmentRepository;
    private final TransportRepository transportRepository;
    private final TransportLineRepository lineRepository;
    private final RecipientCallRepository callRepository;
    private final ShipmentOutbox shipmentOutbox;
    private final DeliveryProperties deliveryProperties;
    private final DeliveryClock clock;

    @Transactional(readOnly = true)
    public DeskResponse get() {
        Agent agent = currentUser.agentWithAgency();
        Map<NextStepType, List<Shipment>> parcels = shipmentRepository.findStoredInAgency(agent.agencyId()).stream()
                .collect(Collectors.groupingBy(parcel -> parcel.nextStep().type()));
        return new DeskResponse(
                parcels.getOrDefault(NextStepType.TO_WAREHOUSE, List.of()).stream()
                        .map(DeskParcelResponse::withSender).toList(),
                lineRepository.findUnconfirmedToAgency(agent.agencyId()).stream().map(Arriving::from).toList(),
                toReady(parcels.getOrDefault(NextStepType.COLLECT, List.of())),
                parcels.getOrDefault(NextStepType.GIVE_BACK, List.of()).stream().map(GiveBack::from).toList(),
                findRoundsOnRoad(agent.cityCode()));
    }

    @Transactional
    public void give(UUID roundId, Set<String> trackingNumbers) {
        Agent agent = currentUser.agentWithAgency();
        Transport round = findRoundOnRoad(roundId, agent);
        List<Shipment> parcels = shipmentRepository.findByTrackingNumberInOrderByTrackingNumber(trackingNumbers);
        ParcelCheck.allFound(trackingNumbers, parcels.stream()
                .filter(parcel -> parcel.getLocation().isAgency(agent.agencyId()))
                .filter(parcel -> parcel.nextStep().type() == NextStepType.TO_WAREHOUSE));

        Instant now = clock.instant();
        lineRepository.saveAll(parcels.stream()
                .map(parcel -> new TransportLine(
                        round, parcel, LineDirection.FROM_AGENCY, parcel.currentAgency(), now))
                .toList());
        parcels.forEach(Shipment::leaveOnRound);
        log.info("{} parcels given to the round {}", parcels.size(), roundId);
    }

    @Transactional
    public void receive(Set<String> trackingNumbers) {
        Agent agent = currentUser.agentWithAgency();
        List<TransportLine> lines = lineRepository.findUnconfirmedToAgency(agent.agencyId()).stream()
                .filter(line -> trackingNumbers.contains(line.getShipment().getTrackingNumber()))
                .toList();
        ParcelCheck.allFound(trackingNumbers, lines.stream().map(TransportLine::getShipment));

        Instant now = clock.instant();
        LocalDate lastDay = clock.today().plusDays(deliveryProperties.daysToCollect());
        for (TransportLine line : lines) {
            line.confirm(agent, now);
            line.getShipment().arriveAtAgency(line.getAgency(), lastDay, agent, now)
                    .ifPresent(shipmentOutbox::addStatusChanged);
        }
        log.info("{} parcels received at the agency {}", lines.size(), agent.agencyId());
    }

    private Transport findRoundOnRoad(UUID roundId, Agent agent) {
        Transport round = transportRepository.findWithLockById(roundId)
                .filter(transport -> transport.getType() == TransportType.ROUND)
                .orElseThrow(() -> new TransportNotFoundException(roundId));
        if (!round.getStartCityCode().equals(agent.cityCode())) {
            throw new AccessDeniedException("This round is in another city");
        }
        if (!round.isOnRoad()) {
            throw new ShipmentConflictException("This round is not on the road anymore");
        }
        return round;
    }

    private List<Round> findRoundsOnRoad(String cityCode) {
        return transportRepository
                .findByTypeAndStartCityCodeAndReturnedAtIsNullOrderByDeparture(TransportType.ROUND, cityCode).stream()
                .map(Round::from)
                .toList();
    }

    private List<Ready> toReady(List<Shipment> parcels) {
        Map<String, Integer> calls = callRepository.countByShipments(parcels).stream()
                .collect(Collectors.toMap(CallCount::getTrackingNumber, CallCount::getTotal));
        return parcels.stream()
                .map(parcel -> Ready.from(parcel, calls.getOrDefault(parcel.getTrackingNumber(), 0)))
                .toList();
    }
}
