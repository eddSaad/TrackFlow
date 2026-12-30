package com.TrackFlow.shipment;

import com.TrackFlow.shipment.dtos.clients.DistanceResponse;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StatisticsApiTest extends CollectionIntegrationTest {

    private static final String STATISTICS = "/v1/api/shipment/admin/statistics";
    private static final String WEEK = "?from=2026-12-17&to=2026-12-23";
    private static final JwtRequestPostProcessor ADMIN = user("ADMIN");

    @Test
    void week_hasTheNumbersOfTheDaysAndOfTheCities() throws Exception {
        prepareWeek();

        String json = statistics(WEEK).andExpect(status().isOk())
                .andExpect(content().json("""
                        {"from":"2026-12-17","to":"2026-12-23",
                         "total":{"newParcels":7,"delivered":3,"homeTries":4,"homeDeliveries":2,
                                  "averageDeliveryHours":27.2},
                         "days":[{"day":"2026-12-17","newParcels":0},{"day":"2026-12-18","newParcels":0},
                                 {"day":"2026-12-19","newParcels":0},{"day":"2026-12-20","newParcels":0},
                                 {"day":"2026-12-21","newParcels":1},{"day":"2026-12-22","newParcels":4},
                                 {"day":"2026-12-23","newParcels":2}],
                         "cities":[{"cityCode":"CAS","newParcels":1,"delivered":2,"homeTries":3,"homeDeliveries":1,
                                    "averageDeliveryHours":38.8},
                                   {"cityCode":"MAR","newParcels":6,"delivered":1,"homeTries":1,"homeDeliveries":1,
                                    "averageDeliveryHours":4.0}]}""", JsonCompareMode.STRICT))
                .andReturn().getResponse().getContentAsString();

        for (String number : List.of("newParcels", "delivered", "homeTries", "homeDeliveries")) {
            assertThat(sum(json, "$.cities[*]." + number)).as(number).isEqualTo(total(json, number));
        }
        assertThat(sum(json, "$.days[*].newParcels")).isEqualTo(total(json, "newParcels"));
    }

    /** Seven parcels: one starts in Casablanca, one stays in Marrakech and the others go from Marrakech to Casablanca. */
    private void prepareWeek() throws Exception {
        clock.set(LocalDateTime.of(2026, 12, 23, 9, 0));
        String toTheAgency = parcel(MAARIF);
        String deliveredAtTheSecondTry = homeParcel(MAARIF, "3");
        String refused = homeParcel(MAARIF, "3");
        String notAttempted = homeParcel(MAARIF, "3");
        String inTheSameCity = homeParcel(DAOUDIATE, "3");
        String canceled = parcel(MAARIF);
        cancel(SARA, canceled, "35").andExpect(status().isOk());
        when(networkClient.getDistance("CAS", "MAR")).thenReturn(new DistanceResponse(285));
        String fromCasablanca = trackingNumber(create(AGENT_OF_MAARIF,
                creationBody(UUID.randomUUID(), GUELIZ, "AGENCY", null, "3", "35")).andExpect(status().isCreated()));

        collectAt(MARRAKECH, SARA, "09:00", toTheAgency, deliveredAtTheSecondTry, refused, notAttempted, inTheSameCity);
        String trip = startedTrip(MARRAKECH, "CAS", toTheAgency, deliveredAtTheSecondTry, refused, notAttempted);
        confirm(CASABLANCA, trip, toTheAgency, deliveredAtTheSecondTry, refused, notAttempted)
                .andExpect(status().isNoContent());
        failedTry(CASABLANCA, notAttempted, "NOT_ATTEMPTED", "TRY_AGAIN");
        failedTry(CASABLANCA, refused, "REFUSED", "SENDER");
        failedTry(CASABLANCA, deliveredAtTheSecondTry, "ABSENT", "TRY_AGAIN");
        goOut(CASABLANCA, deliveredAtTheSecondTry);
        clock.set(LocalDateTime.of(2026, 12, 23, 12, 0));
        deliver(MOUNIR, deliveredAtTheSecondTry).andExpect(status().isNoContent());
        goOut(MARRAKECH, inTheSameCity);
        clock.set(LocalDateTime.of(2026, 12, 23, 13, 0));
        deliver(MOUNIR, inTheSameCity).andExpect(status().isNoContent());
        bringTo(CASABLANCA, AGENT_OF_MAARIF, "13:00", toTheAgency);
        clock.set(LocalDateTime.of(2026, 12, 23, 14, 0));
        act(AGENT_OF_MAARIF, toTheAgency, "hand-over").andExpect(status().isOk());

        // Delivered after 51.5, 26 and 4 hours
        createdAt(toTheAgency, LocalDateTime.of(2026, 12, 21, 10, 30));
        createdAt(deliveredAtTheSecondTry, LocalDateTime.of(2026, 12, 22, 10, 0));
        createdAt(inTheSameCity, LocalDateTime.of(2026, 12, 23, 9, 0));
        createdAt(refused, LocalDateTime.of(2026, 12, 22, 10, 0));
        createdAt(notAttempted, LocalDateTime.of(2026, 12, 22, 11, 0));
        createdAt(canceled, LocalDateTime.of(2026, 12, 22, 12, 0));
        createdAt(fromCasablanca, LocalDateTime.of(2026, 12, 23, 9, 0));
    }

    @Test
    void periodWithoutAnything_hasItsDaysWithZero() throws Exception {
        parcel(MAARIF);

        statistics("?from=2026-11-30&to=2026-12-01").andExpect(status().isOk()).andExpect(content().string("""
                {"from":"2026-11-30","to":"2026-12-01",\
                "total":{"newParcels":0,"delivered":0,"homeTries":0,"homeDeliveries":0,"averageDeliveryHours":null},\
                "days":[{"day":"2026-11-30","newParcels":0},{"day":"2026-12-01","newParcels":0}],"cities":[]}"""));
    }

    /** In July 2025 Morocco was at UTC+1: a day starts and ends at 23:00 UTC. */
    @ParameterizedTest
    @CsvSource({
            "2025-06-30T22:59:00Z, 0, 0, 0",
            "2025-06-30T23:01:00Z, 1, 1, 0",
            "2025-07-07T22:59:00Z, 1, 0, 1",
            "2025-07-07T23:01:00Z, 0, 0, 0"})
    void period_startsAndEndsAtMidnightInMorocco(Instant moment, int counted, int firstDay, int lastDay) throws Exception {
        String parcel = homeParcelInTheWarehouse();
        goOut(MARRAKECH, parcel);
        deliver(MOUNIR, parcel).andExpect(status().isNoContent());
        createdAt(parcel, moment);
        jdbcTemplate.update("UPDATE shipment_status_history SET changed_at = ? WHERE to_status = 'DELIVERED'",
                moment.atOffset(ZoneOffset.UTC));
        jdbcTemplate.update("UPDATE delivery_try SET finished_at = ?", moment.atOffset(ZoneOffset.UTC));

        statistics("?from=2025-07-01&to=2025-07-07").andExpect(status().isOk())
                .andExpect(jsonPath("$.total.newParcels").value(counted))
                .andExpect(jsonPath("$.total.delivered").value(counted))
                .andExpect(jsonPath("$.total.homeTries").value(counted))
                .andExpect(jsonPath("$.total.homeDeliveries").value(counted))
                .andExpect(jsonPath("$.days[*].newParcels", contains(firstDay, 0, 0, 0, 0, 0, lastDay)));
    }

    @Test
    void collectionRequest_countsOnlyWhenTheParcelIsCollected() throws Exception {
        String collection = givenCollection(MOTORBIKE);
        statistics(WEEK).andExpect(jsonPath("$.total.newParcels").value(0)).andExpect(jsonPath("$.cities", hasSize(0)));

        createdAt(collectedParcel(collection), LocalDateTime.of(2026, 12, 23, 14, 0));

        statistics(WEEK).andExpect(jsonPath("$.cities[*].cityCode", contains("MAR")))
                .andExpect(jsonPath("$.cities[0].newParcels").value(1));
    }

    @ParameterizedTest
    @CsvSource({
            "2026-12-23, 2026-12-22, The first day is after the last day",
            "2026-12-23, 2026-12-24, The last day is in the future",
            "2026-11-22, 2026-12-23, The period is longer than 31 days"})
    void invalidPeriod_returns400(String from, String to, String message) throws Exception {
        statistics("?from=" + from + "&to=" + to).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(message));
    }

    @Test
    void periodOf31DaysUntilToday_isAccepted() throws Exception {
        statistics("?from=2026-11-23&to=2026-12-23").andExpect(status().isOk())
                .andExpect(jsonPath("$.days", hasSize(31)));
    }

    @Test
    void today_isTheDayInMorocco() throws Exception {
        clock.set(LocalDateTime.of(2025, 7, 2, 0, 30));

        statistics("?from=2025-07-02&to=2025-07-02").andExpect(status().isOk());
        statistics("?from=2025-07-02&to=2025-07-03").andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @CsvSource({
            "'', Missing parameter: from",
            "?to=2026-12-23, Missing parameter: from",
            "?from=2026-12-23, Missing parameter: to",
            "?from=17/12/2026&to=2026-12-23, Invalid value for parameter: from"})
    void missingOrInvalidDay_returns400(String parameters, String message) throws Exception {
        statistics(parameters).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(message));
    }

    @Test
    void statistics_needThreeQueries_forAnyNumberOfParcelsAndCities() throws Exception {
        assertThat(countQueries(ADMIN, STATISTICS + WEEK)).isEqualTo(3);
        prepareWeek();

        assertThat(countQueries(ADMIN, STATISTICS + WEEK)).isEqualTo(3);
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
        return mockMvc.perform(get(STATISTICS + parameters).with(ADMIN));
    }

    private static JwtRequestPostProcessor user(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    // The creation time comes from the real clock, not from the clock of the tests

    private void createdAt(String parcel, LocalDateTime moment) {
        createdAt(parcel, moment.atZone(MutableClock.CASABLANCA).toInstant());
    }

    private void createdAt(String parcel, Instant moment) {
        jdbcTemplate.update("UPDATE shipment SET created_at = ? WHERE tracking_number = ?",
                moment.atOffset(ZoneOffset.UTC), parcel);
    }

    private static int sum(String json, String path) {
        List<Integer> values = JsonPath.read(json, path);
        return values.stream().mapToInt(Integer::intValue).sum();
    }

    private static int total(String json, String number) {
        return JsonPath.read(json, "$.total." + number);
    }
}
