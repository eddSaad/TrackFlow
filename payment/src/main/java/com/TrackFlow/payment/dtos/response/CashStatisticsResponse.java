package com.TrackFlow.payment.dtos.response;

import com.TrackFlow.payment.repositories.CashMovementRepository.AgencyCash;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toList;

/** The cash of a period, for all the agencies and for each agency with a movement. */
public record CashStatisticsResponse(
        LocalDate from,
        LocalDate to,
        BigDecimal received,
        BigDecimal givenBack,
        BigDecimal total,
        List<Agency> agencies
) {

    public record Agency(UUID agencyId, BigDecimal received, BigDecimal givenBack, BigDecimal total) {

        private static Agency of(UUID agencyId, List<AgencyCash> cash) {
            BigDecimal received = sum(cash, true);
            BigDecimal givenBack = sum(cash, false);
            return new Agency(agencyId, received, givenBack, received.subtract(givenBack));
        }
    }

    public static CashStatisticsResponse of(LocalDate from, LocalDate to, List<AgencyCash> cash) {
        BigDecimal received = sum(cash, true);
        BigDecimal givenBack = sum(cash, false);
        List<Agency> agencies = cash.stream()
                .collect(groupingBy(AgencyCash::getAgencyId, LinkedHashMap::new, toList()))
                .entrySet().stream()
                .map(agency -> Agency.of(agency.getKey(), agency.getValue()))
                .toList();
        return new CashStatisticsResponse(from, to, received, givenBack, received.subtract(givenBack), agencies);
    }

    private static BigDecimal sum(List<AgencyCash> cash, boolean received) {
        return cash.stream()
                .filter(line -> line.getType().isReceived() == received)
                .map(AgencyCash::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2);
    }
}
