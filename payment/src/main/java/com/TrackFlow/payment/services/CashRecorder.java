package com.TrackFlow.payment.services;

import com.TrackFlow.payment.entities.CashMovement;
import com.TrackFlow.payment.events.CashEvent;
import com.TrackFlow.payment.repositories.CashMovementRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saves one movement for each event. */
@Slf4j
@Service
@RequiredArgsConstructor
public class CashRecorder {

    private final CashMovementRepository cashMovementRepository;

    @Transactional
    public void record(CashEvent event) {
        if (cashMovementRepository.existsById(event.eventId())) {
            log.info("Duplicate event ignored: {}", event.eventId());
            return;
        }
        cashMovementRepository.save(CashMovement.builder()
                .id(event.eventId())
                .trackingNumber(event.trackingNumber())
                .type(event.type())
                .amount(event.amount())
                .agencyId(event.agencyId())
                .agentId(event.agentId())
                .agentName(event.agentName())
                .occurredAt(event.occurredAt())
                .build());
        log.info("Cash movement of {}: {} {} MAD", event.trackingNumber(), event.type(), event.amount());
    }
}
