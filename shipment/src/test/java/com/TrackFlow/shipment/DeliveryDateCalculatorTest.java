package com.TrackFlow.shipment;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.delivery.DeliveryDateCalculator;
import com.TrackFlow.shipment.delivery.DeliveryProperties;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class DeliveryDateCalculatorTest {

    private static final ZoneId CASABLANCA = ZoneId.of("Africa/Casablanca");
    private static final DeliveryProperties PROPERTIES =
            new DeliveryProperties(1, 400, 1, LocalTime.of(17, 0), CASABLANCA, 15);

    @ParameterizedTest(name = "received {0}, {1} km, {2}: {3}")
    @CsvSource({
            // Wednesday 23 December 2026
            "2026-12-23T14:00, 285, HOME, 2026-12-26",
            "2026-12-23T17:00, 285, HOME, 2026-12-26",
            "2026-12-23T17:01, 285, HOME, 2026-12-28",
            "2026-12-23T18:00, 285, HOME, 2026-12-28",
            "2026-12-23T14:00, 0, AGENCY, 2026-12-24",
            "2026-12-23T14:00, 400, AGENCY, 2026-12-25",
            "2026-12-23T14:00, 401, AGENCY, 2026-12-26",
            "2026-12-23T14:00, 1535, HOME, 2026-12-30",
            // Saturday after 17:00, then Sunday: both count from Monday 28 December
            "2026-12-26T18:00, 0, AGENCY, 2026-12-29",
            "2026-12-27T10:00, 0, AGENCY, 2026-12-29",
            "2026-12-27T18:00, 0, AGENCY, 2026-12-29"
    })
    void sundaysAndLateReceptions_doNotCount(LocalDateTime received, int km, DeliveryMode mode, LocalDate expected) {
        assertThat(calculate(received.atZone(CASABLANCA).toInstant(), km, mode)).isEqualTo(expected);
    }

    @Test
    void casablanca_isAtUtcInWinter2026() {
        assertThat(CASABLANCA.getRules().getOffset(Instant.parse("2026-12-24T12:00:00Z")))
                .as("Morocco is at UTC+0 since 20 September 2026, but Java %s does not know it: "
                        + "update Java to 21.0.13 or later", Runtime.version())
                .isEqualTo(ZoneOffset.UTC);
    }

    @ParameterizedTest(name = "received at {0}: {1}")
    @CsvSource({
            "2026-12-23T16:30:00Z, 2026-12-24",
            "2026-12-23T17:30:00Z, 2026-12-25"
    })
    void receptionAfterFiveUtc_countsFromTheNextDay(Instant received, LocalDate expected) {
        assertThat(calculate(received, 0, DeliveryMode.AGENCY)).isEqualTo(expected);
    }

    @Test
    void receptionTime_isReadInCasablanca() {
        ZoneOffset offset = CASABLANCA.getRules().getOffset(LocalDateTime.of(2026, 12, 23, 17, 30));
        Instant halfPastFive = LocalDateTime.of(2026, 12, 23, 17, 30).toInstant(offset);

        // The clock of the server is in another time zone, where it is still the morning
        Clock serverClock = Clock.fixed(halfPastFive, ZoneId.of("America/New_York"));

        assertThat(calculator(serverClock).calculate(0, DeliveryMode.AGENCY))
                .isEqualTo(LocalDate.of(2026, 12, 25));
    }

    private static LocalDate calculate(Instant received, int km, DeliveryMode mode) {
        return calculator(Clock.fixed(received, ZoneOffset.UTC)).calculate(km, mode);
    }

    private static DeliveryDateCalculator calculator(Clock clock) {
        return new DeliveryDateCalculator(PROPERTIES, new DeliveryClock(PROPERTIES, clock));
    }
}
