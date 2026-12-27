package com.TrackFlow.shipment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The expected date after a failed home delivery. The parcel is expected on Friday 25 December 2026. */
class DateAfterFailureTest extends HomeDeliveryIntegrationTest {

    @ParameterizedTest(name = "{0} on Wednesday 23 December: {1}")
    @CsvSource({
            "ABSENT, 2026-12-24",
            "NO_PHONE_ANSWER, 2026-12-24",
            "WRONG_ADDRESS, 2026-12-24",
            "PREFERS_AGENCY, 2026-12-24",
            "NOT_ATTEMPTED, 2026-12-24",
            // The parcel goes back
            "REFUSED, 2026-12-25"
    })
    void eachReason(String reason, LocalDate expected) throws Exception {
        String parcel = homeParcelInTheWarehouse();
        goOut(MARRAKECH, parcel);

        fail(MOUNIR, parcel, reason).andExpect(status().isOk());

        assertThat(expectedDate(parcel)).isEqualTo(expected);
    }

    @ParameterizedTest(name = "failed at {0}: {1}")
    @CsvSource({
            "2026-12-25T18:00, 2026-12-26",
            // Saturday, until the last minute, then Sunday
            "2026-12-26T10:00, 2026-12-28",
            "2026-12-26T23:59, 2026-12-28",
            "2026-12-27T10:00, 2026-12-28"
    })
    void sunday_doesNotCount(LocalDateTime failedAt, LocalDate expected) throws Exception {
        String parcel = homeParcelInTheWarehouse();
        goOut(MARRAKECH, parcel);
        clock.set(failedAt);

        fail(MOUNIR, parcel, "ABSENT").andExpect(status().isOk());

        assertThat(expectedDate(parcel)).isEqualTo(expected);
    }

    @Test
    void failureThatIsNotSaved_keepsTheDate() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        goOut(MARRAKECH, parcel);
        doAnswer(call -> {
            throw new IllegalStateException("failure at the end of the transaction");
        }).when(shipmentOutbox).addStatusChanged(any());

        fail(MOUNIR, parcel, "ABSENT").andExpect(status().isInternalServerError());

        assertThat(expectedDate(parcel)).isEqualTo("2026-12-25");
        assertPlace(parcel, "OUT_FOR_DELIVERY", "ON_ROAD", "MAR");
    }

    private LocalDate expectedDate(String parcel) {
        return ((Date) shipment(parcel).get("expected_delivery_date")).toLocalDate();
    }
}
