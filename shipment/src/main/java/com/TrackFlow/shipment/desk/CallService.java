package com.TrackFlow.shipment.desk;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.dtos.requests.AddCallRequest;
import com.TrackFlow.shipment.dtos.response.CallResponse;
import com.TrackFlow.shipment.entities.RecipientCall;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentNotFoundException;
import com.TrackFlow.shipment.repositories.RecipientCallRepository;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import com.TrackFlow.shipment.security.Agent;
import com.TrackFlow.shipment.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Calls of the agents to the recipients. */
@Slf4j
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('AGENT')")
public class CallService {

    private final CurrentUser currentUser;
    private final ShipmentRepository shipmentRepository;
    private final RecipientCallRepository callRepository;
    private final DeliveryClock clock;

    @Transactional(readOnly = true)
    public List<CallResponse> findAll(String trackingNumber) {
        if (!shipmentRepository.existsById(trackingNumber)) {
            throw new ShipmentNotFoundException(trackingNumber);
        }
        return callRepository.findByShipmentTrackingNumberOrderByCalledAt(trackingNumber).stream()
                .map(CallResponse::from)
                .toList();
    }

    @Transactional
    public CallResponse add(String trackingNumber, AddCallRequest request) {
        Agent agent = currentUser.agentWithAgency();
        Shipment shipment = shipmentRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new ShipmentNotFoundException(trackingNumber));
        shipment.checkReadyAtAgencyOf(agent);
        RecipientCall call = callRepository.save(
                new RecipientCall(shipment, request.result(), request.note(), agent, clock.instant()));
        log.info("Call added to the shipment {}", trackingNumber);
        return CallResponse.from(call);
    }
}
