package com.TrackFlow.shipment;

import com.TrackFlow.shipment.clients.IdentityClient;
import com.TrackFlow.shipment.clients.NetworkClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The agent records the requests of his agency. Today is Wednesday 23 December 2026, 14:00. */
class AgentCollectionApiTest extends CollectionIntegrationTest {

    // --- record ---

    @Test
    void request_isRecordedWithoutShipment() throws Exception {
        UUID requestId = UUID.randomUUID();

        recordCollection(SARA, collectionBody(requestId, MAARIF, "HOME", " 12 rue des Tests ", "2026-12-24", "MORNING", true))
                .andExpect(status().isCreated())
                .andExpect(content().json("""
                        {"state":"PLANNED","visitDay":"2026-12-24","halfDay":"MORNING",
                         "sender":{"name":"Omar Client","phone":"+212600000002"},"collectionAddress":"5 rue du Client",
                         "recipient":{"name":"Hind Recipient","phone":"0611111111"},
                         "destination":{"agencyName":"Agence Maârif","cityCode":"CAS"},
                         "deliveryMode":"HOME","streetAddress":"12 rue des Tests","moreThan20Kg":true,
                         "driverName":null,"missedVisits":0,"closingReason":null,"trackingNumber":null,
                         "recordedByName":"Sara Agent","createdAt":"2026-12-23T14:00:00Z","finishedAt":null}""",
                        JsonCompareMode.LENIENT))
                .andExpect(content().string(not(containsString("200001"))));

        assertThat(jdbcTemplate.queryForMap("SELECT * FROM collection_request"))
                .containsEntry("request_id", requestId)
                .containsEntry("customer_id", CUSTOMER_ID)
                .containsEntry("sender_email", "client@example.com")
                .containsEntry("sender_id_type", "CIN")
                .containsEntry("sender_id_number", "CL200001")
                .containsEntry("recipient_email", "hind@example.com")
                .containsEntry("origin_agency_id", GUELIZ)
                .containsEntry("origin_city_code", "MAR")
                .containsEntry("driver_id", null);
        assertThat(shipmentRepository.count()).isZero();
        assertThat(outboxEventRepository.count()).isZero();
    }

    @Test
    void sameRequestId_returnsTheFirstRequest() throws Exception {
        String body = collectionBody(UUID.randomUUID());
        String id = recordedCollection(body);

        recordCollection(SARA, body).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        recordCollection(agent("Colleague", GUELIZ), body).andExpect(status().isConflict());

        assertCount(1);
        verify(identityClient, times(1)).findOrCreateCustomer(any());
    }

    @ParameterizedTest(name = "{0} {1} is accepted")
    @CsvSource({"2026-12-23, AFTERNOON", "2026-12-24, MORNING", "2026-12-26, AFTERNOON", "2026-12-30, AFTERNOON"})
    void visitDay_isAccepted(String day, String halfDay) throws Exception {
        recordCollection(SARA, bodyWithVisit(day, halfDay)).andExpect(status().isCreated());
    }

    @ParameterizedTest(name = "{0} {1} is refused: {2}")
    @CsvSource({
            "2026-12-27, MORNING, There is no visit on Sunday",
            "2026-12-22, AFTERNOON, This visit time is already over",
            "2026-12-23, MORNING, This visit time is already over",
            "2026-12-31, MORNING, The visit must be in the next 7 days"
    })
    void visitDay_isRefused(String day, String halfDay, String message) throws Exception {
        assertRefused(400, recordCollection(SARA, bodyWithVisit(day, halfDay))
                .andExpect(jsonPath("$.message").value(message)));
    }

    @Test
    void halfDayOfToday_isRefusedFromItsEnd() throws Exception {
        clock.set(LocalDateTime.of(2026, 12, 23, 12, 59, 59));
        recordCollection(SARA, bodyWithVisit("2026-12-23", "MORNING")).andExpect(status().isCreated());

        clock.set(LocalDateTime.of(2026, 12, 23, 13, 0));
        recordCollection(SARA, bodyWithVisit("2026-12-23", "MORNING")).andExpect(status().isBadRequest());
        clock.set(LocalDateTime.of(2026, 12, 23, 18, 0));
        recordCollection(SARA, bodyWithVisit("2026-12-23", "AFTERNOON")).andExpect(status().isBadRequest());
    }

    @Test
    void route_followsTheRulesOfTheShipments() throws Exception {
        UUID unknown = UUID.randomUUID();
        when(networkClient.getAgency(unknown)).thenThrow(answer(404, NetworkClient.class, "network"));

        assertRefused(400, recordCollection(SARA, bodyWithDelivery(unknown, "AGENCY", null)));
        assertRefused(400, recordCollection(SARA, bodyWithDelivery(CLOSED_AGENCY, "AGENCY", null)));
        assertRefused(400, recordCollection(SARA, bodyWithDelivery(GUELIZ, "AGENCY", null)));
        assertRefused(400, recordCollection(SARA, bodyWithDelivery(MAARIF, "HOME", null)));
        assertRefused(400, recordCollection(SARA, bodyWithDelivery(MAARIF, "AGENCY", "12 rue des Tests")));
        assertRefused(409, recordCollection(agent("Agent Closed", CLOSED_AGENCY), collectionBody(UUID.randomUUID())));
        assertRefused(403, recordCollection(agent("No Agency", null), collectionBody(UUID.randomUUID())));
        recordCollection(SARA, bodyWithDelivery(GUELIZ, "HOME", "12 rue des Tests")).andExpect(status().isCreated());
    }

    @ParameterizedTest
    @ValueSource(strings = {"requestId", "sender", "collectionAddress", "recipient", "destinationAgencyId",
            "deliveryMode", "visitDay", "halfDay", "moreThan20Kg", "idType", "idNumber"})
    void missingField_isRefused(String field) throws Exception {
        assertRefused(400, recordCollection(SARA,
                collectionBody(UUID.randomUUID()).replace("\"" + field + "\"", "\"other\"")));
    }

    @Test
    void idOfAnotherName_isRefused() throws Exception {
        when(identityClient.findOrCreateCustomer(any())).thenThrow(answer(409, IdentityClient.class, "identity"));

        recordCollection(SARA, collectionBody(UUID.randomUUID())).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This ID belongs to another name"));

        assertCount(0);
    }

    // --- lists ---

    @Test
    void lists_areSortedByDayThenHalfDay_andOnlyOfTheAgency() throws Exception {
        String saturday = recordedCollection(bodyWithVisit("2026-12-26", "MORNING"));
        String afternoon = recordedCollection(bodyWithVisit("2026-12-24", "AFTERNOON"));
        String morning = recordedCollection(bodyWithVisit("2026-12-24", "MORNING"));
        String missed = givenCollection(MOTORBIKE);
        failVisit(MOUNIR, missed, "NOBODY_HOME").andExpect(status().isOk());
        String collected = givenCollection(MOTORBIKE);
        String parcel = collectedParcel(collected);
        String canceled = recordedCollection();
        clock.set(LocalDateTime.of(2026, 12, 23, 15, 0));
        cancelCollection(SARA, canceled).andExpect(status().isOk());

        getAs(agent("Colleague", GUELIZ), AGENT_COLLECTIONS).andExpect(status().isOk())
                .andExpect(jsonPath("$.planned[*].id", contains(morning, afternoon, saturday)))
                .andExpect(jsonPath("$.toCallAgain[*].id", contains(missed)))
                .andExpect(jsonPath("$.toCallAgain[0].missedVisits").value(1))
                .andExpect(jsonPath("$.finishedToday[*].id", contains(canceled, collected)))
                .andExpect(jsonPath("$.finishedToday[0].closingReason").value("CANCELED_BY_SENDER"))
                .andExpect(jsonPath("$.finishedToday[1].trackingNumber").value(parcel))
                .andExpect(jsonPath("$.finishedToday[1].driverName").value("Mounir Motorbike"))
                .andExpect(content().string(not(containsString("200001"))))
                .andExpect(content().string(not(containsString("idNumber"))));
        for (var other : List.of(AGENT_OF_DAOUDIATE, AGENT_OF_MAARIF)) {
            getAs(other, AGENT_COLLECTIONS).andExpect(jsonPath("$.planned", empty()))
                    .andExpect(jsonPath("$.toCallAgain", empty())).andExpect(jsonPath("$.finishedToday", empty()));
        }

        clock.set(LocalDateTime.of(2026, 12, 24, 0, 0));
        getAs(SARA, AGENT_COLLECTIONS).andExpect(jsonPath("$.finishedToday", empty()))
                .andExpect(jsonPath("$.toCallAgain[*].id", contains(missed)));
    }

    // --- new visit ---

    @Test
    void newVisit_isPlannedWithoutDriver_afterAMissedOne() throws Exception {
        String id = givenCollection(MOTORBIKE);
        planVisit(SARA, id, "2026-12-26", "AFTERNOON").andExpect(status().isConflict());
        failVisit(MOUNIR, id, "NO_ANSWER").andExpect(status().isOk());

        planVisit(AGENT_OF_DAOUDIATE, id, "2026-12-26", "AFTERNOON").andExpect(status().isNotFound());
        planVisit(SARA, id, "2026-12-27", "AFTERNOON").andExpect(status().isBadRequest());
        assertCollection(id, "TO_CALL_AGAIN", null);
        planVisit(SARA, id, "2026-12-26", "AFTERNOON").andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("PLANNED"))
                .andExpect(jsonPath("$.visitDay").value("2026-12-26"))
                .andExpect(jsonPath("$.halfDay").value("AFTERNOON"))
                .andExpect(jsonPath("$.missedVisits").value(1));

        assertThat(collection(id)).containsEntry("driver_id", null).containsEntry("driver_name", null);
        planVisit(SARA, id, "2026-12-28", "MORNING").andExpect(status().isConflict());
        getAs(MARRAKECH, CITY_COLLECTIONS).andExpect(jsonPath("$.toGive[*].id", contains(id)));
    }

    // --- cancel ---

    @Test
    void cancel_isPossibleUntilTheParcelIsCollected_andPaysNothing() throws Exception {
        String withoutDriver = recordedCollection();
        String withDriver = givenCollection(MOTORBIKE);
        String toCallAgain = givenCollection(MOTORBIKE);
        failVisit(MOUNIR, toCallAgain, "NO_ANSWER").andExpect(status().isOk());

        for (String id : new String[]{withoutDriver, withDriver, toCallAgain}) {
            cancelCollection(AGENT_OF_DAOUDIATE, id).andExpect(status().isNotFound());
            cancelCollection(SARA, id).andExpect(status().isOk())
                    .andExpect(jsonPath("$.state").value("CLOSED"))
                    .andExpect(jsonPath("$.closingReason").value("CANCELED_BY_SENDER"));
            cancelCollection(SARA, id).andExpect(status().isConflict());
        }
        assertThat(outboxEventRepository.count()).isZero();

        String collected = givenCollection(MOTORBIKE);
        collectedParcel(collected);
        cancelCollection(SARA, collected).andExpect(status().isConflict());
        assertCollection(collected, "COLLECTED", null);
        cancelCollection(SARA, UUID.randomUUID().toString()).andExpect(status().isNotFound());
        cancelCollection(SARA, "unknown").andExpect(status().isBadRequest());
    }

    private static String bodyWithVisit(String day, String halfDay) {
        return collectionBody(UUID.randomUUID(), MAARIF, "AGENCY", null, day, halfDay, false);
    }

    private static String bodyWithDelivery(UUID destinationAgencyId, String mode, String streetAddress) {
        return collectionBody(UUID.randomUUID(), destinationAgencyId, mode, streetAddress, "2026-12-24", "MORNING", false);
    }

    /** A refused request never creates a customer. */
    private void assertRefused(int status, ResultActions result) throws Exception {
        result.andExpect(status().is(status));
        assertCount(0);
        verify(identityClient, never()).findOrCreateCustomer(any());
    }

    private void assertCount(int expected) {
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM collection_request", Integer.class))
                .isEqualTo(expected);
    }
}
