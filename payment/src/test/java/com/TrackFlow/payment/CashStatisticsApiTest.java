package com.TrackFlow.payment;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static com.TrackFlow.payment.CashEvents.event;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CashStatisticsApiTest extends PaymentIntegrationTest {

    private static final String STATISTICS = "/v1/api/payment/admin/statistics";
    private static final String WEEK = "?from=2026-12-19&to=2026-12-25";
    private static final UUID FIRST = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID SECOND = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Test
    void week_hasTheFourTypes_perAgency() throws Exception {
        move("SHIPMENT_PAID", "76.50", FIRST, "2026-12-19T09:00:00Z");
        move("SHIPMENT_PAID", "35", FIRST, "2026-12-20T09:00:00Z");
        move("COLLECTED_AT_HOME", "96", FIRST, "2026-12-21T09:00:00Z");
        move("REFUND", "15.25", FIRST, "2026-12-22T09:00:00Z");
        move("RETURN_FEE", "35", SECOND, "2026-12-25T09:00:00Z");
        move("REFUND", "76", SECOND, "2026-12-25T10:00:00Z");

        String json = statistics(WEEK).andExpect(status().isOk()).andExpect(content().string("""
                {"from":"2026-12-19","to":"2026-12-25","received":242.50,"givenBack":91.25,"total":151.25,\
                "agencies":[{"agencyId":"11111111-1111-1111-1111-111111111111",\
                "received":207.50,"givenBack":15.25,"total":192.25},\
                {"agencyId":"22222222-2222-2222-2222-222222222222",\
                "received":35.00,"givenBack":76.00,"total":-41.00}]}"""))
                .andReturn().getResponse().getContentAsString();

        for (String amount : List.of("received", "givenBack", "total")) {
            List<Number> agencies = JsonPath.read(json, "$.agencies[*]." + amount);
            Number total = JsonPath.read(json, "$." + amount);
            assertThat(agencies.stream().map(number -> new BigDecimal(number.toString()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add)).as(amount).isEqualByComparingTo(total.toString());
        }
    }

    @Test
    void periodWithoutAnything_hasTotalsOfZero() throws Exception {
        move("SHIPMENT_PAID", "76", FIRST, "2026-12-25T09:00:00Z");

        statistics("?from=2026-12-01&to=2026-12-07").andExpect(status().isOk()).andExpect(content().string("""
                {"from":"2026-12-01","to":"2026-12-07","received":0.00,"givenBack":0.00,"total":0.00,"agencies":[]}"""));
    }

    /** In July 2025 Morocco was at UTC+1: a day starts and ends at 23:00 UTC. */
    @ParameterizedTest
    @CsvSource({
            "2025-06-30T22:59:00Z, 0",
            "2025-06-30T23:01:00Z, 76",
            "2025-07-07T22:59:00Z, 76",
            "2025-07-07T23:01:00Z, 0"})
    void period_startsAndEndsAtMidnightInMorocco(String moment, int total) throws Exception {
        move("SHIPMENT_PAID", "76", FIRST, moment);

        statistics("?from=2025-07-01&to=2025-07-07").andExpect(jsonPath("$.total").value(total));
    }

    @ParameterizedTest
    @CsvSource({
            "2026-12-25, 2026-12-24, The first day is after the last day",
            "2026-12-25, 2026-12-26, The last day is in the future",
            "2026-11-24, 2026-12-25, The period is longer than 31 days"})
    void invalidPeriod_returns400(String from, String to, String message) throws Exception {
        statistics("?from=" + from + "&to=" + to).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(message));
    }

    @Test
    void periodOf31DaysUntilToday_isAccepted() throws Exception {
        statistics("?from=2026-11-25&to=2026-12-25").andExpect(status().isOk());
    }

    @Test
    void today_isTheDayInMorocco() throws Exception {
        clock.set("2025-07-01T23:30:00Z");

        statistics("?from=2025-07-02&to=2025-07-02").andExpect(status().isOk());
        statistics("?from=2025-07-02&to=2025-07-03").andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @CsvSource({
            "'', Missing parameter: from",
            "?to=2026-12-25, Missing parameter: from",
            "?from=2026-12-25, Missing parameter: to",
            "?from=19/12/2026&to=2026-12-25, Invalid value for parameter: from"})
    void missingOrInvalidDay_returns400(String parameters, String message) throws Exception {
        statistics(parameters).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(message));
    }

    @ParameterizedTest
    @ValueSource(strings = {"AGENT", "DISPATCHER", "DELIVERY_PERSON", "CUSTOMER", "SERVICE"})
    void otherRoles_areRefused(String role) throws Exception {
        mockMvc.perform(get(STATISTICS + WEEK).with(user(role))).andExpect(status().isForbidden());
    }

    @Test
    void withoutToken_isRefused() throws Exception {
        mockMvc.perform(get(STATISTICS + WEEK)).andExpect(status().isUnauthorized());
    }

    private ResultActions statistics(String parameters) throws Exception {
        return mockMvc.perform(get(STATISTICS + parameters).with(user("ADMIN")));
    }

    private static JwtRequestPostProcessor user(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private void move(String type, String amount, UUID agencyId, String occurredAt) {
        consumer.onShipmentCash(event(UUID.randomUUID(), "TF-1", type, amount, agencyId, SARA_ID, "Sara Agent", occurredAt));
    }
}
