package com.TrackFlow.shipment;

import com.TrackFlow.shipment.clients.IdentityClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DispatchApiTest extends TransportIntegrationTest {

    private static final String ROUNDS = DISPATCH_API + "/rounds";
    private static final String TRIPS = DISPATCH_API + "/trips";
    private static final String ARRIVALS = DISPATCH_API + "/arrivals";

    private int startedTransports;

    @Override
    protected ResultActions startRound(JwtRequestPostProcessor dispatcher, String time, UUID driverId) throws Exception {
        return counted(super.startRound(dispatcher, time, driverId));
    }

    @Override
    protected ResultActions startTrip(JwtRequestPostProcessor dispatcher, String city, UUID driverId, String... parcels)
            throws Exception {
        return counted(super.startTrip(dispatcher, city, driverId, parcels));
    }

    private ResultActions counted(ResultActions result) {
        startedTransports += result.andReturn().getResponse().getStatus() == 201 ? 1 : 0;
        return result;
    }

    // --- rounds ---

    @Test
    void plannedRounds_onlyTheNextOneHasTheWaitingParcels() throws Exception {
        String toBring = parcel(DAOUDIATE);
        collectAt(MARRAKECH, SARA, "09:00", toBring);
        String toPickUp = parcel(MAARIF);

        getAs(MARRAKECH, ROUNDS).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].time", contains("09:00", "12:00", "17:00")))
                .andExpect(jsonPath("$[*].state", contains("BACK", "TO_PREPARE", "TO_PREPARE")))
                .andExpect(content().json("""
                        [{"driver":{"id":"%s","name":"Vera Van"},
                          "agencies":[{"agencyName":"Agence Guéliz","toBring":[],
                                       "toPickUp":[{"trackingNumber":"%s"}]}]},
                         {"id":null,"driver":null,"agencies":[
                          {"agencyId":"%s","agencyName":"Agence Daoudiate",
                           "toBring":[{"trackingNumber":"%s","weightKg":3,"reason":"DELIVERY"}],"toPickUp":[]},
                          {"agencyId":"%s","agencyName":"Agence Guéliz","toBring":[],
                           "toPickUp":[{"trackingNumber":"%s","weightKg":3,"reason":"DELIVERY"}]}]},
                         {"agencies":[]}]"""
                        .formatted(VAN, toBring, DAOUDIATE, toBring, GUELIZ, toPickUp)));

        startRound(MARRAKECH, "12:00", VAN).andExpect(status().isCreated())
                .andExpect(jsonPath("$.state").value("ON_ROAD"))
                .andExpect(jsonPath("$.agencies[0].toBring[0].trackingNumber").value(toBring));
        getAs(MARRAKECH, ROUNDS)
                .andExpect(jsonPath("$[*].state", contains("BACK", "ON_ROAD", "TO_PREPARE")))
                .andExpect(jsonPath("$[2].agencies[*].agencyName", contains("Agence Guéliz")));
        getAs(CASABLANCA, ROUNDS).andExpect(jsonPath("$[*].state", contains("TO_PREPARE", "TO_PREPARE")))
                .andExpect(jsonPath("$[0].agencies", empty()));
    }

    @Test
    void sunday_hasNoPlannedRound_butARoundCanStart() throws Exception {
        clock.set(LocalDateTime.of(2026, 12, 27, 10, 0));
        getAs(MARRAKECH, ROUNDS).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));

        startedRound(MARRAKECH, "10:15");

        getAs(MARRAKECH, ROUNDS).andExpect(jsonPath("$[*].time", contains("10:15")));
    }

    @Test
    void roundsOfYesterday_areNotShown() throws Exception {
        confirm(MARRAKECH, startedRound(MARRAKECH, "12:00")).andExpect(status().isNoContent());

        clock.set(LocalDateTime.of(2026, 12, 24, 0, 30));

        getAs(MARRAKECH, ROUNDS).andExpect(jsonPath("$[*].state", contains("TO_PREPARE", "TO_PREPARE")));
        startedRound(MARRAKECH, "12:00");
    }

    @Test
    void secondRoundAtTheSameTime_isRefused_exceptInAnotherCity() throws Exception {
        startedRound(MARRAKECH, "12:00");

        assertRefused(409, startRound(MARRAKECH, "12:00", OTHER_VAN));
        startRound(CASABLANCA, "12:00", OTHER_VAN).andExpect(status().isCreated());
    }

    @Test
    void driverAlreadyOnTheRoad_isRefused_untilHeIsBack() throws Exception {
        String round = startedRound(MARRAKECH, "12:00");
        assertRefused(409, startRound(MARRAKECH, "17:00", VAN));

        confirm(MARRAKECH, round).andExpect(status().isNoContent());

        startRound(MARRAKECH, "17:00", VAN).andExpect(status().isCreated());
    }

    @Test
    void wrongDriver_isRefused() throws Exception {
        String parcel = parcelInTheWarehouse(MAARIF);

        assertRefused(400, startRound(MARRAKECH, "17:00", TRUCK));
        assertRefused(400, startRound(MARRAKECH, "17:00", UUID.randomUUID()));
        assertRefused(400, startTrip(MARRAKECH, "CAS", VAN, parcel));
        assertPlace(parcel, "AT_ORIGIN_WAREHOUSE", "WAREHOUSE", "MAR");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"time\":\"25:00\",\"driverId\":\"00000000-0000-0000-0000-000000000001\"}",
            "{\"time\":\"12:00\"}", "{\"time\":\"12:00\",\"driverId\":\"abc\"}"})
    void invalidRound_returns400(String body) throws Exception {
        assertRefused(400, sendAs(MARRAKECH, ROUNDS, body));
    }

    // --- trips ---

    @Test
    void trips_showTheWaitingParcelsAndTheTripsOfToday() throws Exception {
        String waiting = parcel(MAARIF);
        String leaving = parcel(MAARIF);
        collectAt(MARRAKECH, SARA, "12:00", waiting, leaving);

        startTrip(MARRAKECH, "CAS", TRUCK, leaving).andExpect(status().isCreated())
                .andExpect(jsonPath("$.parcels[0].target.agencyName").value("Agence Maârif"))
                .andExpect(jsonPath("$.parcels[0].deliveryMode").value("AGENCY"));

        getAs(MARRAKECH, TRIPS).andExpect(status().isOk()).andExpect(content().json("""
                {"destinations":[{"cityCode":"CAS","distanceKm":285,
                                  "parcels":[{"trackingNumber":"%s","weightKg":3,"reason":"DELIVERY",
                                              "deliveryMode":"AGENCY",
                                              "target":{"agencyName":"Agence Maârif","cityCode":"CAS"}}]}],
                 "trips":[{"destinationCityCode":"CAS","state":"ON_ROAD","departure":"2026-12-23T14:00:00Z",
                           "driver":{"id":"%s","name":"Tarik Truck"},
                           "parcels":[{"trackingNumber":"%s","deliveryMode":"AGENCY",
                                       "target":{"agencyName":"Agence Maârif","cityCode":"CAS"}}]}]}"""
                .formatted(waiting, TRUCK, leaving)));
        getAs(CASABLANCA, TRIPS).andExpect(jsonPath("$.trips", empty()));
    }

    @Test
    void trip_isAllOrNothing() throws Exception {
        String good = parcelInTheWarehouse(MAARIF);
        String atTheAgency = parcel(MAARIF);

        assertRefused(409, startTrip(MARRAKECH, "CAS", TRUCK, good, atTheAgency, "TF-UNKNOWN")
                .andExpect(jsonPath("$.trackingNumbers", containsInAnyOrder("TF-UNKNOWN", atTheAgency))));
        assertPlace(good, "AT_ORIGIN_WAREHOUSE", "WAREHOUSE", "MAR");
        assertThat(statusEvents(good)).isEqualTo(1);
    }

    @Test
    void parcelOfAnotherCityOrAnotherDestination_isRefused() throws Exception {
        String toCasablanca = parcelInTheWarehouse(MAARIF);

        assertRefused(409, startTrip(CASABLANCA, "CAS", TRUCK, toCasablanca));
        assertRefused(409, startTrip(MARRAKECH, "TNG", TRUCK, toCasablanca)
                .andExpect(jsonPath("$.trackingNumbers", contains(toCasablanca))));
    }

    @Test
    void parcelAlreadyLoaded_isRefused() throws Exception {
        String parcel = parcelInTheWarehouse(MAARIF);
        startedTrip(MARRAKECH, "CAS", parcel);

        startTrip(MARRAKECH, "CAS", OTHER_TRUCK, parcel).andExpect(status().isConflict())
                .andExpect(jsonPath("$.trackingNumbers", contains(parcel)));
    }

    @Test
    void tripWithoutParcel_returns400() throws Exception {
        assertRefused(400, startTrip(MARRAKECH, "CAS", TRUCK));
    }

    // --- arrivals ---

    @Test
    void arrivals_showWhereTheParcelsComeFromAndTheirNextStep() throws Exception {
        String brought = parcelInTheWarehouse(DAOUDIATE);
        String pickedUp = parcel(MAARIF);
        String round = startedRound(MARRAKECH, "17:00");
        give(SARA, round, pickedUp).andExpect(status().isNoContent());

        getAs(MARRAKECH, ARRIVALS).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(content().json("""
                        [{"id":"%s","type":"ROUND","state":"ON_ROAD","startCityCode":"MAR",
                          "scheduledAt":"2026-12-23T17:00:00",
                          "driver":{"name":"Vera Van"}}]""".formatted(round)))
                .andExpect(jsonPath("$[0].parcels[?(@.trackingNumber == '%s')].agencyName", pickedUp)
                        .value("Agence Guéliz"))
                .andExpect(jsonPath("$[0].parcels[?(@.trackingNumber == '%s')].nextStep.type", pickedUp).value("TRIP"))
                .andExpect(jsonPath("$[0].parcels[?(@.trackingNumber == '%s')].nextStep.type", brought).value("ROUND"));
        getAs(CASABLANCA, ARRIVALS).andExpect(jsonPath("$", empty()));
    }

    @Test
    void missingParcel_canBeConfirmedLater() throws Exception {
        String found = parcel(MAARIF);
        String missing = parcel(MAARIF);
        collectAt(MARRAKECH, SARA, "12:00", found, missing);
        String trip = startedTrip(MARRAKECH, "CAS", found, missing);

        confirm(CASABLANCA, trip, found).andExpect(status().isNoContent());

        assertPlace(missing, "IN_TRANSIT", "ON_ROAD", "CAS");
        getAs(CASABLANCA, ARRIVALS)
                .andExpect(jsonPath("$[0].scheduledAt").value(nullValue()))
                .andExpect(jsonPath("$[0].state").value("BACK"))
                .andExpect(jsonPath("$[0].driver.name").value("Tarik Truck"))
                .andExpect(jsonPath("$[0].parcels[*].trackingNumber", contains(missing)))
                .andExpect(jsonPath("$[0].parcels[0].missing").value(true));

        clock.set(LocalDateTime.of(2026, 12, 24, 9, 0));
        confirm(CASABLANCA, trip, found).andExpect(status().isConflict());
        confirm(CASABLANCA, trip, missing).andExpect(status().isNoContent());

        assertPlace(missing, "AT_DESTINATION_WAREHOUSE", "WAREHOUSE", "CAS");
        getAs(CASABLANCA, ARRIVALS).andExpect(jsonPath("$", empty()));
        assertThat(jdbcTemplate.queryForList("""
                SELECT returned_at FROM transport WHERE type = 'TRIP' AND returned_at < TIMESTAMP '2026-12-24 00:00:00'"""))
                .hasSize(1);
    }

    @Test
    void parcelNotLeftAtTheAgency_isInTheWarehouseAgain() throws Exception {
        String parcel = parcelInTheWarehouse(DAOUDIATE);
        String round = startedRound(MARRAKECH, "17:00");

        confirm(MARRAKECH, round, parcel).andExpect(status().isNoContent());

        assertPlace(parcel, "AT_ORIGIN_WAREHOUSE", "WAREHOUSE", "MAR");
        assertThat(statusEvents(parcel)).isEqualTo(1);
        receive(AGENT_OF_DAOUDIATE, parcel).andExpect(status().isConflict());
        startRound(MARRAKECH, "18:00", VAN).andExpect(status().isCreated())
                .andExpect(jsonPath("$.agencies[0].toBring[0].trackingNumber").value(parcel));
    }

    @Test
    void vanBackWithNothing_isShownUntilItIsBack() throws Exception {
        String round = startedRound(MARRAKECH, "12:00");
        getAs(MARRAKECH, ARRIVALS).andExpect(jsonPath("$[0].id").value(round))
                .andExpect(jsonPath("$[0].parcels", empty()));

        confirm(MARRAKECH, round).andExpect(status().isNoContent());

        getAs(MARRAKECH, ARRIVALS).andExpect(jsonPath("$", empty()));
        getAs(MARRAKECH, ROUNDS).andExpect(jsonPath("$[0].state").value("BACK"));
    }

    @Test
    void arrivalInAnotherCity_isRefused() throws Exception {
        String parcel = parcelInTheWarehouse(MAARIF);
        String trip = startedTrip(MARRAKECH, "CAS", parcel);

        confirm(MARRAKECH, trip, parcel).andExpect(status().isForbidden());
        confirm(CASABLANCA, UUID.randomUUID().toString()).andExpect(status().isNotFound());
        confirm(CASABLANCA, "abc").andExpect(status().isBadRequest());
        assertPlace(parcel, "IN_TRANSIT", "ON_ROAD", "CAS");
    }

    @Test
    void arrival_isAllOrNothing() throws Exception {
        String parcel = parcelInTheWarehouse(MAARIF);
        String trip = startedTrip(MARRAKECH, "CAS", parcel);

        confirm(CASABLANCA, trip, parcel, "TF-UNKNOWN").andExpect(status().isConflict())
                .andExpect(jsonPath("$.trackingNumbers", contains("TF-UNKNOWN")));

        assertPlace(parcel, "IN_TRANSIT", "ON_ROAD", "CAS");
        getAs(CASABLANCA, ARRIVALS).andExpect(jsonPath("$[0].state").value("ON_ROAD"));
    }

    // --- identity unavailable ---

    @Test
    void identityUnavailable_returns503_andSavesNothing() throws Exception {
        String parcel = parcelInTheWarehouse(MAARIF);
        reset(identityClient);
        when(identityClient.getDrivers()).thenThrow(answer(503, IdentityClient.class, "identity"));

        assertRefused(503, startTrip(MARRAKECH, "CAS", TRUCK, parcel)
                .andExpect(jsonPath("$.message").value("Identity service unavailable")));
        verify(identityClient, times(3)).getDrivers();

        reset(identityClient);
        when(identityClient.getDrivers()).thenThrow(noAnswer(IdentityClient.class, "identity"));
        assertRefused(503, startRound(MARRAKECH, "17:00", VAN));

        assertPlace(parcel, "AT_ORIGIN_WAREHOUSE", "WAREHOUSE", "MAR");
    }

    // --- steps ---

    private String parcelInTheWarehouse(UUID destination) throws Exception {
        String parcel = parcel(destination);
        collectAt(MARRAKECH, SARA, "12:00", parcel);
        return parcel;
    }

    /** A refused request has saved no transport: the first ones were started before it. */
    private void assertRefused(int status, ResultActions result) throws Exception {
        result.andExpect(status().is(status));
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM transport", Integer.class))
                .isEqualTo(startedTransports);
    }
}
