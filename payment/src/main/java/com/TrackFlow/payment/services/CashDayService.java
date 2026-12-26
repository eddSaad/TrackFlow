package com.TrackFlow.payment.services;

import com.TrackFlow.payment.configurations.PaymentProperties;
import com.TrackFlow.payment.dtos.response.CashDayResponse;
import com.TrackFlow.payment.entities.CashMovement;
import com.TrackFlow.payment.exceptions.InvalidDateException;
import com.TrackFlow.payment.repositories.CashMovementRepository;
import com.TrackFlow.payment.security.Agent;
import com.TrackFlow.payment.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** The cash of one day at the agency of the logged-in agent. */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('AGENT')")
public class CashDayService {

    private final CurrentUser currentUser;
    private final CashMovementRepository cashMovementRepository;
    private final PaymentProperties properties;
    private final Clock clock;

    /** @param date null for today */
    public CashDayResponse get(LocalDate date, boolean onlyMine) {
        Agent agent = currentUser.agent();
        LocalDate today = LocalDate.now(clock.withZone(properties.timeZone()));
        LocalDate day = date == null ? today : date;
        if (day.isAfter(today)) {
            throw new InvalidDateException("The date is in the future");
        }
        return CashDayResponse.of(day, findMovements(agent, day, onlyMine));
    }

    private List<CashMovement> findMovements(Agent agent, LocalDate day, boolean onlyMine) {
        Instant start = startOf(day);
        Instant end = startOf(day.plusDays(1));
        return onlyMine
                ? cashMovementRepository.findByAgent(agent.agencyId(), agent.id(), start, end)
                : cashMovementRepository.findByAgency(agent.agencyId(), start, end);
    }

    private Instant startOf(LocalDate day) {
        return day.atStartOfDay(properties.timeZone()).toInstant();
    }
}
