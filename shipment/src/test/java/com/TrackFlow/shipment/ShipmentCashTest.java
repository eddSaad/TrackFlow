package com.TrackFlow.shipment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Refunds and return fees. The parcel costs 35 MAD: 25 for the base and 10 for the distance. */
class ShipmentCashTest extends TransportIntegrationTest {

    // --- cancel ---

    @Test
    void cancelAtTheAgency_refundsTheFullPrice_whenTheParcelIsGivenBack() throws Exception {
        String parcel = parcel(MAARIF);
        assertCash(readAs(SARA, parcel), 35, null, null);
        assertCash(readAs(AGENT_OF_MAARIF, parcel), null, null, null);

        assertCash(cancel(SARA, parcel, "35").andExpect(status().isOk()), null, "REFUND", 35);
        assertThat(cashEvents(parcel)).containsExactly("SHIPMENT_PAID 35.00");

        assertCash(giveBack(SARA, parcel, "35").andExpect(status().isOk()), null, "REFUND", 35);
        assertThat(cashEvents(parcel)).containsExactlyInAnyOrder("SHIPMENT_PAID 35.00", "REFUND 35.00");
        assertCash(readAs(SARA, parcel), null, "REFUND", 35);
    }

    @Test
    void cancelAtTheWarehouse_keepsTheFee() throws Exception {
        String parcel = canceledAtTheWarehouse("15");
        bringTo(MARRAKECH, SARA, "17:00", parcel);

        giveBack(SARA, parcel, "15").andExpect(status().isOk());

        assertThat(cashEvents(parcel)).containsExactlyInAnyOrder("SHIPMENT_PAID 35.00", "REFUND 15.00");
    }

    @Test
    void parcelThatReachedTheWarehouseMeanwhile_isNotCanceledForTheOldRefund() throws Exception {
        String parcel = parcel(MAARIF);
        assertCash(readAs(SARA, parcel), 35, null, null);
        collectAt(MARRAKECH, SARA, "12:00", parcel);

        assertWrongAmount(cancel(SARA, parcel, "35"), 15);

        assertPlace(parcel, "AT_ORIGIN_WAREHOUSE", "WAREHOUSE", "MAR");
        assertThat(statusEvents(parcel)).isEqualTo(1);
        cancel(SARA, parcel, "15").andExpect(status().isOk());
    }

    @Test
    void wrongRefund_isRefused_andNothingChanges() throws Exception {
        String parcel = parcel(MAARIF);

        assertWrongAmount(cancel(SARA, parcel, "34.99"), 35);

        assertPlace(parcel, "RECEIVED_AT_AGENCY", "AGENCY", "MAR");
        assertThat(statusEvents(parcel)).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "-1", "35.001"})
    void missingOrInvalidAmount_returns400(String amount) throws Exception {
        String parcel = parcel(MAARIF);

        cancel(SARA, parcel, amount).andExpect(status().isBadRequest());
        giveBack(SARA, parcel, amount).andExpect(status().isBadRequest());
    }

    @Test
    void newRates_changeTheRefundOfTheNextCancelsOnly() throws Exception {
        String canceled = canceledAtTheWarehouse("15");
        String notCanceled = parcel(MAARIF);
        collectAt(MARRAKECH, SARA, "17:00", notCanceled);

        setWarehouseCancelFee("30");

        assertCash(readAs(SARA, canceled), null, "REFUND", 15);
        assertCash(readAs(SARA, notCanceled), 5, null, null);
        bringTo(MARRAKECH, SARA, "18:00", canceled);
        giveBack(SARA, canceled, "15").andExpect(status().isOk());
        assertThat(cashEvents(canceled)).contains("REFUND 15.00");
    }

    @Test
    void feeAboveThePrice_refundsNothing_withoutEvent() throws Exception {
        setWarehouseCancelFee("50");
        String parcel = canceledAtTheWarehouse("0");
        bringTo(MARRAKECH, SARA, "18:00", parcel);

        assertCash(giveBack(SARA, parcel, "0").andExpect(status().isOk()), null, "REFUND", 0);

        assertThat(cashEvents(parcel)).containsExactly("SHIPMENT_PAID 35.00");
    }

    // --- give back ---

    @Test
    void returnedParcel_isGivenBackForTheReturnFee() throws Exception {
        String parcel = trackingNumber(create(SARA, creationBody(
                UUID.randomUUID(), MAARIF, "AGENCY", null, "12")).andExpect(status().isCreated()));
        moveToMaarif(parcel);
        assertCash(readAs(AGENT_OF_MAARIF, parcel), null, null, null);
        clock.set(LocalDateTime.of(2027, 1, 8, 9, 0));
        assertCash(act(AGENT_OF_MAARIF, parcel, "send-back").andExpect(status().isOk()), null, "RETURN_FEE", 35);
        returnToGueliz(parcel);

        assertWrongAmount(giveBack(SARA, parcel, "56"), 35);
        assertThat(cashEvents(parcel)).containsExactly("SHIPMENT_PAID 56.00");
        assertCash(giveBack(SARA, parcel, "35").andExpect(status().isOk()), null, "RETURN_FEE", 35);

        assertThat(cashEvents(parcel)).containsExactlyInAnyOrder("SHIPMENT_PAID 56.00", "RETURN_FEE 35.00");
        assertCash(readAs(SARA, parcel), null, "RETURN_FEE", 35);
    }

    @Test
    void parcelGivenBackTwice_isPaidOnce() throws Exception {
        String parcel = parcel(MAARIF);
        cancel(SARA, parcel, "35").andExpect(status().isOk());

        giveBack(SARA, parcel, "35").andExpect(status().isOk());
        giveBack(SARA, parcel, "35").andExpect(status().isConflict())
                .andExpect(jsonPath("$.expectedAmount").doesNotExist());

        assertThat(cashEvents(parcel)).hasSize(2);
    }

    @Test
    void failureAfterTheCashEvent_keepsTheParcelAtTheAgency() throws Exception {
        String parcel = parcel(MAARIF);
        cancel(SARA, parcel, "35").andExpect(status().isOk());
        doAnswer(call -> {
            call.callRealMethod();
            throw new IllegalStateException("failure at the end of the transaction");
        }).when(shipmentOutbox).addCash(any(), any(), any(), any());

        giveBack(SARA, parcel, "35").andExpect(status().isInternalServerError());

        assertThat(cashEvents(parcel)).containsExactly("SHIPMENT_PAID 35.00");
        readAs(SARA, parcel).andExpect(jsonPath("$.givenBackAt").value(nullValue()));
    }

    // --- steps ---

    private String canceledAtTheWarehouse(String refund) throws Exception {
        String parcel = parcel(MAARIF);
        collectAt(MARRAKECH, SARA, "12:00", parcel);
        assertCash(readAs(SARA, parcel), Integer.valueOf(refund), null, null);
        assertCash(cancel(SARA, parcel, refund).andExpect(status().isOk()), null, "REFUND", Integer.valueOf(refund));
        return parcel;
    }

    private void returnToGueliz(String parcel) throws Exception {
        collectAt(CASABLANCA, AGENT_OF_MAARIF, "12:00", parcel);
        String trip = startedTrip(CASABLANCA, "MAR", parcel);
        confirm(MARRAKECH, trip, parcel).andExpect(status().isNoContent());
        bringTo(MARRAKECH, SARA, "12:00", parcel);
    }

    private void setWarehouseCancelFee(String fee) {
        doReturn(new BigDecimal(fee)).when(pricingProperties).warehouseCancelFee();
    }

    private static void assertCash(ResultActions result, Integer cancelRefund, String type, Integer amount)
            throws Exception {
        result.andExpect(jsonPath("$.cancelRefund").value(cancelRefund));
        if (type == null) {
            result.andExpect(jsonPath("$.settlement").value(nullValue()));
        } else {
            result.andExpect(jsonPath("$.settlement.type").value(type))
                    .andExpect(jsonPath("$.settlement.amount").value(amount));
        }
    }

    private static void assertWrongAmount(ResultActions result, int expectedAmount) throws Exception {
        result.andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The right amount is " + expectedAmount + ".00 MAD"))
                .andExpect(jsonPath("$.expectedAmount").value(expectedAmount));
    }
}
