package com.TrackFlow.shipment.entities.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Why a home delivery failed. */
@Getter
@RequiredArgsConstructor
public enum FailureReason {
    ABSENT(true),
    NO_PHONE_ANSWER(true),
    WRONG_ADDRESS(true),
    PREFERS_AGENCY(false),
    REFUSED(false),
    /** Not enough time today. */
    NOT_ATTEMPTED(false);

    private final boolean countedAsTry;
}
