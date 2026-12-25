package com.TrackFlow.shipment;

import org.junit.jupiter.api.Test;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DriverApiTest extends HomeDeliveryIntegrationTest {

    private static final String TRANSPORT = DRIVER_API + "/transport";
    private static final List<String> PERSONAL_DATA = List.of("Hind", "Omar", "611111111", "600000002", "example.com");

    @Test
    void deliveries_showOnlyThePersonalDataThatTheDriverNeeds() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        giveHome(MARRAKECH, MOTORBIKE, parcel).andExpect(status().isNoContent());
        getAs(MOUNIR, DELIVERIES).andExpect(status().isOk()).andExpect(content().json("""
                {"toTake":[{"trackingNumber":"%s","weightKg":3,"streetAddress":"12 rue des Tests"}],
                 "toDeliver":[],"toBringBack":[]}""".formatted(parcel), JsonCompareMode.STRICT));

        take(MOUNIR, parcel).andExpect(status().isNoContent());
        getAs(MOUNIR, DELIVERIES).andExpect(content().json("""
                {"toTake":[],"toBringBack":[],
                 "toDeliver":[{"trackingNumber":"%s","weightKg":3,"streetAddress":"12 rue des Tests","cityCode":"MAR",
                               "recipient":{"name":"Hind Recipient","phone":"0611111111"},"tryNumber":1}]}"""
                .formatted(parcel), JsonCompareMode.STRICT));

        fail(MOUNIR, parcel, "ABSENT").andExpect(status().isOk());
        getAs(MOUNIR, DELIVERIES).andExpect(content().json("""
                {"toTake":[],"toDeliver":[],
                 "toBringBack":[{"trackingNumber":"%s","weightKg":3,"reason":"ABSENT","next":"TRY_AGAIN"}]}"""
                .formatted(parcel), JsonCompareMode.STRICT));

        confirmHome(MARRAKECH, MOTORBIKE, parcel).andExpect(status().isNoContent());
        assertNoDelivery(MOUNIR);
    }

    @Test
    void parcelOfAnotherDriver_isNotFound() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        goOut(MARRAKECH, parcel);

        assertNoDelivery(MINA);
        deliver(MINA, parcel).andExpect(status().isNotFound());
        fail(MINA, parcel, "ABSENT").andExpect(status().isNotFound());
        fail(MINA, "TF-UNKNOWN", "ABSENT").andExpect(status().isNotFound());
        assertPlace(parcel, "OUT_FOR_DELIVERY", "ON_ROAD", "MAR");
    }

    @Test
    void parcelNowWithAnotherDriver_isNotFoundForTheFirstOne() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        failedTry(MARRAKECH, parcel, "ABSENT", "TRY_AGAIN");
        giveHome(MARRAKECH, OTHER_MOTORBIKE, parcel).andExpect(status().isNoContent());
        take(MINA, parcel).andExpect(status().isNoContent());

        deliver(MOUNIR, parcel).andExpect(status().isNotFound());
        deliver(MINA, parcel).andExpect(status().isNoContent());
    }

    @Test
    void take_isAllOrNothing() throws Exception {
        String mine = homeParcelInTheWarehouse("09:00", "3");
        String ofMina = homeParcelInTheWarehouse("09:10", "3");
        giveHome(MARRAKECH, MOTORBIKE, mine).andExpect(status().isNoContent());
        giveHome(MARRAKECH, OTHER_MOTORBIKE, ofMina).andExpect(status().isNoContent());

        take(MOUNIR, mine, ofMina).andExpect(status().isConflict())
                .andExpect(jsonPath("$.trackingNumbers", contains(ofMina)));
        assertPlace(mine, "AT_ORIGIN_WAREHOUSE", "WAREHOUSE", "MAR");

        take(MOUNIR, mine).andExpect(status().isNoContent());
        take(MOUNIR, mine).andExpect(status().isConflict());
    }

    @Test
    void parcelNotTakenYet_cannotBeDelivered() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        giveHome(MARRAKECH, MOTORBIKE, parcel).andExpect(status().isNoContent());

        deliver(MOUNIR, parcel).andExpect(status().isConflict());
        fail(MOUNIR, parcel, "ABSENT").andExpect(status().isConflict());
    }

    @Test
    void invalidRequests_return400() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        goOut(MARRAKECH, parcel);

        for (String body : List.of("{}", "{\"receivedBy\":\"OTHER\"}", "{\"receivedBy\":\"OTHER\",\"name\":\" \"}",
                "{\"receivedBy\":\"DOG\"}",
                "{\"receivedBy\":\"OTHER\",\"name\":\"%s\"}".formatted("a".repeat(101)))) {
            deliver(MOUNIR, parcel, body).andExpect(status().isBadRequest());
        }
        fail(MOUNIR, parcel, "RAIN").andExpect(status().isBadRequest());
        sendAs(MOUNIR, DELIVERIES + "/" + parcel + "/failed", "{}").andExpect(status().isBadRequest());
        take(MOUNIR).andExpect(status().isBadRequest());
        assertPlace(parcel, "OUT_FOR_DELIVERY", "ON_ROAD", "MAR");
    }

    @Test
    void vanDriver_hasARoundAndHomeDeliveries() throws Exception {
        String home = homeParcelInTheWarehouse("09:00", "50");
        String toLeave = parcel(DAOUDIATE);
        String left = parcel(DAOUDIATE);
        collectAt(MARRAKECH, SARA, "09:10", toLeave, left);
        String taken = parcel(MAARIF);
        String toPickUp = parcel(MAARIF);
        String round = startedRound(MARRAKECH, "17:00");
        receive(AGENT_OF_DAOUDIATE, left).andExpect(status().isNoContent());
        give(SARA, round, taken).andExpect(status().isNoContent());
        giveHome(MARRAKECH, VAN, home).andExpect(status().isNoContent());
        take(VERA, home).andExpect(status().isNoContent());

        getAs(VERA, DELIVERIES).andExpect(jsonPath("$.toDeliver[0].trackingNumber").value(home));
        assertNoPersonalData(getAs(VERA, TRANSPORT).andExpect(status().isOk())
                .andExpect(jsonPath("$.agencies", hasSize(2)))
                .andExpect(content().json("""
                        {"type":"ROUND","scheduledAt":"2026-12-23T17:00:00","destinationCityCode":null,"parcels":[],
                         "agencies":[
                          {"agencyId":"%s","agencyName":"Agence Daoudiate","toPickUp":[],"taken":[],
                           "toLeave":[{"trackingNumber":"%s","weightKg":3,"reason":"DELIVERY"}],
                           "left":[{"trackingNumber":"%s"}]},
                          {"agencyId":"%s","agencyName":"Agence Guéliz","toLeave":[],"left":[],
                           "toPickUp":[{"trackingNumber":"%s"}],"taken":[{"trackingNumber":"%s"}]}]}"""
                        .formatted(DAOUDIATE, toLeave, left, GUELIZ, toPickUp, taken))));
        confirm(MARRAKECH, round, toLeave, taken).andExpect(status().isNoContent());
        getAs(VERA, TRANSPORT).andExpect(status().isNoContent());
    }

    @Test
    void trip_showsItsDestinationAndItsParcels() throws Exception {
        String parcel = homeParcel(MAARIF, "3");
        collectAt(MARRAKECH, SARA, "09:00", parcel);
        startedTrip(MARRAKECH, "CAS", parcel);

        assertNoPersonalData(getAs(TARIK, TRANSPORT).andExpect(status().isOk()).andExpect(content().json("""
                {"type":"TRIP","destinationCityCode":"CAS","scheduledAt":null,"agencies":[],
                 "parcels":[{"trackingNumber":"%s","weightKg":3,"reason":"DELIVERY"}]}""".formatted(parcel))));
        getAs(VERA, TRANSPORT).andExpect(status().isNoContent()).andExpect(content().string(""));
        assertNoDelivery(TARIK);
    }

    private void assertNoDelivery(JwtRequestPostProcessor driver) throws Exception {
        getAs(driver, DELIVERIES).andExpect(status().isOk()).andExpect(content()
                .json("{\"toTake\":[],\"toDeliver\":[],\"toBringBack\":[]}", JsonCompareMode.STRICT));
    }

    private void assertNoPersonalData(ResultActions result) throws Exception {
        for (String value : PERSONAL_DATA) {
            result.andExpect(content().string(not(containsString(value))));
        }
    }
}
