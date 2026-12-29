package com.TrackFlow.payment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static com.TrackFlow.payment.CashEvents.event;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CashDayApiTest extends PaymentIntegrationTest {

    @Test
    void day_hasItsMovementsAndItsTotals_latestFirst() throws Exception {
        saraMoves("TF-1", "SHIPMENT_PAID", "76.50", "2026-12-25T09:00:00Z");
        saraMoves("TF-3", "RETURN_FEE", "35.00", "2026-12-25T11:00:00Z");
        saraMoves("TF-2", "REFUND", "15.25", "2026-12-25T10:00:00Z");

        getDay(SARA, "").andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "\"received\":111.50,\"givenBack\":15.25,\"total\":96.25")))
                .andExpect(content().json("""
                        {"date":"2026-12-25","movements":[
                          {"occurredAt":"2026-12-25T11:00:00Z","trackingNumber":"TF-3","type":"RETURN_FEE",
                           "agentName":"Sara Agent","amount":35.00},
                          {"occurredAt":"2026-12-25T10:00:00Z","trackingNumber":"TF-2","type":"REFUND",
                           "agentName":"Sara Agent","amount":15.25},
                          {"occurredAt":"2026-12-25T09:00:00Z","trackingNumber":"TF-1","type":"SHIPMENT_PAID",
                           "agentName":"Sara Agent","amount":76.50}],
                         "received":111.50,"givenBack":15.25,"total":96.25}""", JsonCompareMode.STRICT));
    }

    @Test
    void moreGivenBackThanReceived_hasANegativeTotal() throws Exception {
        saraMoves("TF-1", "REFUND", "76.00", "2026-12-25T09:00:00Z");

        getDay(SARA, "").andExpect(jsonPath("$.total").value(-76)).andExpect(jsonPath("$.movements[0].amount").value(76));
    }

    /** On 1 July 2025 Morocco was at UTC+1: the day starts and ends at 23:00 UTC. */
    @Test
    void day_startsAndEndsAtMidnightInCasablanca() throws Exception {
        saraMoves("TF-BEFORE", "SHIPMENT_PAID", "1", "2025-06-30T22:59:59Z");
        saraMoves("TF-FIRST", "SHIPMENT_PAID", "10", "2025-06-30T23:00:00Z");
        saraMoves("TF-LAST", "SHIPMENT_PAID", "20", "2025-07-01T22:59:59Z");
        saraMoves("TF-AFTER", "SHIPMENT_PAID", "100", "2025-07-01T23:00:00Z");

        getDay(SARA, "?date=2025-07-01")
                .andExpect(jsonPath("$.movements[*].trackingNumber", contains("TF-LAST", "TF-FIRST")))
                .andExpect(jsonPath("$.total").value(30));
        getDay(SARA, "?date=2025-06-30").andExpect(jsonPath("$.total").value(1));
        getDay(SARA, "?date=2025-07-02").andExpect(jsonPath("$.total").value(100));
    }

    @Test
    void today_isTheDayInCasablanca() throws Exception {
        clock.set("2025-07-01T23:30:00Z");

        getDay(SARA, "").andExpect(jsonPath("$.date").value("2025-07-02"));
        getDay(SARA, "?date=2025-07-02").andExpect(status().isOk());
        getDay(SARA, "?date=2025-07-03").andExpect(status().isBadRequest());
    }

    @Test
    void onlyMine_hidesTheMovementsOfTheColleagues() throws Exception {
        saraMoves("TF-1", "SHIPMENT_PAID", "76", "2026-12-25T09:00:00Z");
        move("TF-2", "SHIPMENT_PAID", "35", GUELIZ, OMAR_ID, "2026-12-25T10:00:00Z");

        getDay(SARA, "?onlyMine=true").andExpect(jsonPath("$.movements[*].trackingNumber", contains("TF-1")))
                .andExpect(jsonPath("$.total").value(76));
        getDay(SARA, "?onlyMine=false").andExpect(jsonPath("$.total").value(111));
        getDay(SARA, "").andExpect(jsonPath("$.total").value(111));
    }

    /** The driver brings this cash to the warehouse. */
    @Test
    void cashCollectedAtHome_isNotInTheCashOfTheAgency() throws Exception {
        saraMoves("TF-1", "SHIPMENT_PAID", "76", "2026-12-25T09:00:00Z");
        saraMoves("TF-2", "COLLECTED_AT_HOME", "96", "2026-12-25T10:00:00Z");

        for (String filter : new String[]{"", "?onlyMine=true"}) {
            getDay(SARA, filter).andExpect(jsonPath("$.movements[*].trackingNumber", contains("TF-1")))
                    .andExpect(jsonPath("$.received").value(76))
                    .andExpect(jsonPath("$.total").value(76));
        }
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cash_movement", Integer.class)).isEqualTo(2);
    }

    @Test
    void movementsOfAnotherAgency_areNeverShown() throws Exception {
        saraMoves("TF-1", "SHIPMENT_PAID", "76", "2026-12-25T09:00:00Z");
        move("TF-2", "SHIPMENT_PAID", "35", MAARIF, SARA_ID, "2026-12-25T10:00:00Z");

        for (String filter : new String[]{"?agencyId=" + MAARIF, "?onlyMine=true&agencyId=" + MAARIF}) {
            getDay(SARA, filter).andExpect(jsonPath("$.movements[*].trackingNumber", contains("TF-1")));
        }
        getDay(agent(OMAR_ID, MAARIF), "").andExpect(jsonPath("$.movements[*].trackingNumber", contains("TF-2")));
    }

    @Test
    void emptyDay_hasTotalsOfZero() throws Exception {
        getDay(SARA, "?date=2026-12-24").andExpect(status().isOk()).andExpect(content().string("""
                {"date":"2026-12-24","movements":[],"received":0.00,"givenBack":0.00,"total":0.00}"""));
    }

    @Test
    void futureDate_returns400() throws Exception {
        getDay(SARA, "?date=2026-12-26").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The date is in the future"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"?date=25/12/2026", "?date=2026-13-01", "?onlyMine=maybe"})
    void invalidParameter_returns400(String parameters) throws Exception {
        getDay(SARA, parameters).andExpect(status().isBadRequest());
    }

    private ResultActions getDay(JwtRequestPostProcessor agent, String parameters) throws Exception {
        return mockMvc.perform(get(DAY + parameters).with(agent));
    }

    private void saraMoves(String trackingNumber, String type, String amount, String occurredAt) {
        move(trackingNumber, type, amount, GUELIZ, SARA_ID, occurredAt);
    }

    private void move(String trackingNumber, String type, String amount, UUID agencyId, UUID agentId, String occurredAt) {
        consumer.onShipmentCash(event(UUID.randomUUID(), trackingNumber, type, amount, agencyId, agentId, "Sara Agent",
                occurredAt));
    }
}
