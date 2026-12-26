package com.TrackFlow.shipment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DeskApiTest extends TransportIntegrationTest {

    private static final String OMAR = "{\"name\":\"Omar Client\",\"phone\":\"+212600000002\"}";
    private static final String HIND = "{\"name\":\"Hind Recipient\",\"phone\":\"0611111111\"}";

    @Test
    void desk_hasFourListsAndTheRoundsOnTheRoad() throws Exception {
        String ready = parcel(DAOUDIATE);
        collectAt(MARRAKECH, SARA, "09:00", ready);
        bringTo(MARRAKECH, AGENT_OF_DAOUDIATE, "10:00", ready);
        String arriving = parcel(DAOUDIATE);
        collectAt(MARRAKECH, SARA, "11:00", arriving);
        String toSend = parcel(MAARIF);
        String canceled = parcel(MAARIF);
        cancel(SARA, canceled, "35").andExpect(status().isOk());
        String round = startedRound(MARRAKECH, "12:00");
        addCall(AGENT_OF_DAOUDIATE, ready, "{\"result\":\"NO_ANSWER\"}");
        addCall(AGENT_OF_DAOUDIATE, ready, "{\"result\":\"ANSWERED\"}");

        getAs(SARA, DESK_API).andExpect(status().isOk())
                .andExpect(jsonPath("$.arriving", empty())).andExpect(jsonPath("$.ready", empty()))
                .andExpect(content().json("""
                        {"toSend":[{"trackingNumber":"%s","weightKg":3,"reason":"DELIVERY"}],
                         "giveBack":[{"trackingNumber":"%s","reason":"CANCELED","settlement":{"type":"REFUND","amount":35}}],
                         "rounds":[{"id":"%s","time":"12:00","driverName":"Vera Van"}]}"""
                        .formatted(toSend, canceled, round)));
        getAs(AGENT_OF_DAOUDIATE, DESK_API)
                .andExpect(jsonPath("$.toSend", empty())).andExpect(jsonPath("$.giveBack", empty()))
                .andExpect(content().json("""
                        {"arriving":[{"trackingNumber":"%s","reason":"DELIVERY","missing":false}],
                         "ready":[{"trackingNumber":"%s","weightKg":3,"lastDayToCollect":"2027-01-07","calls":2}]}"""
                        .formatted(arriving, ready)));
        getAs(AGENT_OF_MAARIF, DESK_API).andExpect(jsonPath("$.rounds", empty()));
    }

    @Test
    void desk_showsTheRecipientForACollection_andTheSenderInTheOtherLists() throws Exception {
        String ready = parcel(DAOUDIATE);
        collectAt(MARRAKECH, SARA, "09:00", ready);
        bringTo(MARRAKECH, AGENT_OF_DAOUDIATE, "10:00", ready);
        String arriving = parcel(DAOUDIATE);
        collectAt(MARRAKECH, SARA, "11:00", arriving);
        parcel(MAARIF);
        cancel(SARA, parcel(MAARIF), "35").andExpect(status().isOk());
        startedRound(MARRAKECH, "12:00");

        assertPerson(SARA, "toSend", OMAR, "Agence Maârif", "CAS");
        assertPerson(SARA, "giveBack", OMAR, "Agence Guéliz", "MAR");
        assertPerson(AGENT_OF_DAOUDIATE, "arriving", HIND, "Agence Daoudiate", "MAR");
        assertPerson(AGENT_OF_DAOUDIATE, "ready", HIND, "Agence Daoudiate", "MAR");
    }

    @Test
    void desk_showsTheSenderOfAParcelThatGoesBack() throws Exception {
        String returning = parcel(DAOUDIATE);
        collectAt(MARRAKECH, SARA, "09:00", returning);
        bringTo(MARRAKECH, AGENT_OF_DAOUDIATE, "10:00", returning);
        clock.set(LocalDateTime.of(2027, 2, 1, 9, 0));
        act(AGENT_OF_DAOUDIATE, returning, "send-back").andExpect(status().isOk());
        assertPerson(AGENT_OF_DAOUDIATE, "toSend", OMAR, "Agence Guéliz", "MAR");

        collectAt(MARRAKECH, AGENT_OF_DAOUDIATE, "11:00", returning);
        startedRound(MARRAKECH, "12:00");

        assertPerson(SARA, "arriving", OMAR, "Agence Guéliz", "MAR");
    }

    private void assertPerson(JwtRequestPostProcessor agent, String list, String person, String agency, String city)
            throws Exception {
        getAs(agent, DESK_API).andExpect(jsonPath("$." + list, hasSize(1))).andExpect(content().json("""
                {"%s":[{"person":%s,"target":{"agencyName":"%s","cityCode":"%s"},"deliveryMode":"AGENCY"}]}"""
                .formatted(list, person, agency, city)));
    }

    @Test
    void give_isRefusedForAWrongRound() throws Exception {
        String parcel = parcel(MAARIF);
        String back = startedRound(MARRAKECH, "12:00");
        confirm(MARRAKECH, back).andExpect(status().isNoContent());

        give(SARA, back, parcel).andExpect(status().isConflict());
        give(SARA, startedRound(CASABLANCA, "12:00"), parcel).andExpect(status().isForbidden());
        give(SARA, UUID.randomUUID().toString(), parcel).andExpect(status().isNotFound());

        assertPlace(parcel, "RECEIVED_AT_AGENCY", "AGENCY", "MAR");
    }

    @Test
    void give_isAllOrNothing() throws Exception {
        String good = parcel(MAARIF);
        String alreadyGiven = parcel(MAARIF);
        String round = startedRound(MARRAKECH, "12:00");
        give(SARA, round, alreadyGiven).andExpect(status().isNoContent());

        give(SARA, round, good, alreadyGiven).andExpect(status().isConflict())
                .andExpect(jsonPath("$.trackingNumbers", contains(alreadyGiven)));

        assertPlace(good, "RECEIVED_AT_AGENCY", "AGENCY", "MAR");
    }

    @Test
    void parcelOfAnotherAgency_isNeitherGivenNorReceived() throws Exception {
        String parcel = parcel(DAOUDIATE);
        String round = startedRound(MARRAKECH, "12:00");
        give(AGENT_OF_DAOUDIATE, round, parcel).andExpect(status().isConflict());
        give(SARA, round, parcel).andExpect(status().isNoContent());
        confirm(MARRAKECH, round, parcel).andExpect(status().isNoContent());
        startedRound(MARRAKECH, "17:00");

        receive(SARA, parcel).andExpect(status().isConflict())
                .andExpect(jsonPath("$.trackingNumbers", contains(parcel)));

        assertPlace(parcel, "AT_ORIGIN_WAREHOUSE", "ON_ROAD", "MAR");
    }

    @Test
    void receive_isAllOrNothing() throws Exception {
        String parcel = parcel(DAOUDIATE);
        collectAt(MARRAKECH, SARA, "12:00", parcel);
        startedRound(MARRAKECH, "17:00");

        receive(AGENT_OF_DAOUDIATE, parcel, "TF-UNKNOWN").andExpect(status().isConflict())
                .andExpect(jsonPath("$.trackingNumbers", contains("TF-UNKNOWN")));

        assertPlace(parcel, "AT_ORIGIN_WAREHOUSE", "ON_ROAD", "MAR");
    }

    @Test
    void parcelLeftAtTheAgencyButNotConfirmed_isMissing_thenReceivedLater() throws Exception {
        String parcel = parcel(DAOUDIATE);
        collectAt(MARRAKECH, SARA, "12:00", parcel);
        confirm(MARRAKECH, startedRound(MARRAKECH, "17:00")).andExpect(status().isNoContent());
        getAs(AGENT_OF_DAOUDIATE, DESK_API).andExpect(jsonPath("$.arriving[0].missing").value(true));

        receive(AGENT_OF_DAOUDIATE, parcel).andExpect(status().isNoContent());

        assertPlace(parcel, "READY_TO_COLLECT", "AGENCY", "MAR");
        getAs(MARRAKECH, DISPATCH_API + "/arrivals").andExpect(jsonPath("$", empty()));
    }

    @Test
    void parcelOnTheRoad_isNotCanceled() throws Exception {
        String parcel = parcel(MAARIF);
        give(SARA, startedRound(MARRAKECH, "12:00"), parcel).andExpect(status().isNoContent());

        readAs(SARA, parcel).andExpect(jsonPath("$.allowedActions", empty()));
        cancel(SARA, parcel, "35").andExpect(status().isConflict());

        assertPlace(parcel, "RECEIVED_AT_AGENCY", "ON_ROAD", "MAR");
    }

    @Test
    void handOverAndSendBack_areReservedForTheAgencyOfTheParcel() throws Exception {
        String parcel = parcel(MAARIF);
        act(SARA, parcel, "hand-over").andExpect(status().isConflict());
        giveBack(SARA, parcel, "35").andExpect(status().isConflict());
        moveToMaarif(parcel);
        clock.set(LocalDateTime.of(2027, 2, 1, 9, 0));

        act(SARA, parcel, "hand-over").andExpect(status().isForbidden());
        act(SARA, parcel, "send-back").andExpect(status().isForbidden());
        readAs(SARA, parcel).andExpect(jsonPath("$.allowedActions", empty()));

        assertPlace(parcel, "READY_TO_COLLECT", "AGENCY", "CAS");
    }

    @Test
    void calls_areReadByEveryAgent_butAddedByTheAgencyOfTheParcel() throws Exception {
        String parcel = parcel(MAARIF);
        addCall(SARA, parcel, "{\"result\":\"ANSWERED\"}").andExpect(status().isConflict());
        moveToMaarif(parcel);

        addCall(SARA, parcel, "{\"result\":\"ANSWERED\"}").andExpect(status().isForbidden());
        addCall(AGENT_OF_MAARIF, parcel, "{\"result\":\"NO_ANSWER\",\"note\":\" \"}").andExpect(status().isCreated());
        addCall(AGENT_OF_MAARIF, parcel, "{\"result\":\"ANSWERED\",\"note\":\"Comes tomorrow\"}")
                .andExpect(status().isCreated());

        getAs(SARA, calls(parcel)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.result == 'ANSWERED')].note").value("Comes tomorrow"))
                .andExpect(jsonPath("$[0].agentName").value("Nadia Other"))
                .andExpect(jsonPath("$[0].calledAt").value("2026-12-23T14:00:00Z"));
        assertPlace(parcel, "READY_TO_COLLECT", "AGENCY", "CAS");
        assertThat(statusEvents(parcel)).isEqualTo(4);
        getAs(SARA, calls("TF-UNKNOWN")).andExpect(status().isNotFound());
        addCall(SARA, "TF-UNKNOWN", "{\"result\":\"ANSWERED\"}").andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"result\":\"MAYBE\"}", "TOO_LONG"})
    void invalidCall_returns400(String body) throws Exception {
        String tooLong = "{\"result\":\"ANSWERED\",\"note\":\"" + "x".repeat(201) + "\"}";

        addCall(SARA, "TF-1", body.equals("TOO_LONG") ? tooLong : body).andExpect(status().isBadRequest());
    }

    private ResultActions addCall(JwtRequestPostProcessor agent, String parcel, String body) throws Exception {
        return sendAs(agent, calls(parcel), body);
    }

    private static String calls(String parcel) {
        return AGENT_API + "/" + parcel + "/calls";
    }
}
