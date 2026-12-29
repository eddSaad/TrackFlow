package com.TrackFlow.shipment.dtos.requests;

import com.TrackFlow.shipment.entities.enums.HalfDay;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record PlanVisitRequest(@NotNull LocalDate visitDay, @NotNull HalfDay halfDay) {
}
