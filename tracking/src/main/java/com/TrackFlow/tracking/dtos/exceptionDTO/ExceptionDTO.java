package com.TrackFlow.tracking.dtos.exceptionDTO;

import java.time.Instant;

public record ExceptionDTO(
        Instant date,
        String message
) {
}