package com.TrackFlow.payment.dtos.response;

import com.TrackFlow.payment.entities.CashMovement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** The cash of one agency on one day. The total is what was received minus what was given back. */
public record CashDayResponse(
        LocalDate date,
        List<CashMovementResponse> movements,
        BigDecimal received,
        BigDecimal givenBack,
        BigDecimal total
) {

    public static CashDayResponse of(LocalDate date, List<CashMovement> movements) {
        BigDecimal received = sum(movements, true);
        BigDecimal givenBack = sum(movements, false);
        return new CashDayResponse(date, movements.stream().map(CashMovementResponse::from).toList(),
                received, givenBack, received.subtract(givenBack));
    }

    private static BigDecimal sum(List<CashMovement> movements, boolean received) {
        return movements.stream()
                .filter(movement -> movement.getType().isReceived() == received)
                .map(CashMovement::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2);
    }
}
