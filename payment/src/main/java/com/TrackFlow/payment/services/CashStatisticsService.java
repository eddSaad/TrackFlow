package com.TrackFlow.payment.services;

import com.TrackFlow.payment.configurations.PaymentProperties;
import com.TrackFlow.payment.dtos.response.CashStatisticsResponse;
import com.TrackFlow.payment.exceptions.InvalidDateException;
import com.TrackFlow.payment.repositories.CashMovementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** The cash of a period for the admin. */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class CashStatisticsService {

    private static final int MAX_DAYS = 31;

    private final CashMovementRepository cashMovementRepository;
    private final PaymentProperties properties;
    private final Clock clock;

    /** Both days are included. */
    public CashStatisticsResponse get(LocalDate from, LocalDate to) {
        checkPeriod(from, to);
        return CashStatisticsResponse.of(from, to,
                cashMovementRepository.sumByAgencyAndType(startOf(from), startOf(to.plusDays(1))));
    }

    private void checkPeriod(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new InvalidDateException("The first day is after the last day");
        }
        if (to.isAfter(LocalDate.now(clock.withZone(properties.timeZone())))) {
            throw new InvalidDateException("The last day is in the future");
        }
        if (ChronoUnit.DAYS.between(from, to) >= MAX_DAYS) {
            throw new InvalidDateException("The period is longer than " + MAX_DAYS + " days");
        }
    }

    private Instant startOf(LocalDate day) {
        return day.atStartOfDay(properties.timeZone()).toInstant();
    }
}
