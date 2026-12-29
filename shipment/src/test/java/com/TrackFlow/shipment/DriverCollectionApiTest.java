package com.TrackFlow.shipment;

import com.TrackFlow.shipment.clients.NetworkClient;
import com.TrackFlow.shipment.dtos.clients.AgencyResponse;
import com.TrackFlow.shipment.entities.OutboxEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The driver visits the senders, and creates the shipments at the door. */
@ExtendWith(OutputCaptureExtension.class)
class DriverCollectionApiTest extends CollectionIntegrationTest {

    // --- list ---

    @Test
    void list_hasThePlannedVisits_theParcelsToBringBack_andTheCash() throws Exception {
        String id = givenCollection(MOTORBIKE);
        String parcel = collectedParcel(givenCollection(MOTORBIKE));

        getAs(MOUNIR, DRIVER_COLLECTIONS).andExpect(status().isOk()).andExpect(content().json("""
                {"planned":[{"id":"%s","visitDay":"2026-12-24","halfDay":"MORNING","late":false,
                   "sender":{"name":"Omar Client","phone":"+212600000002"},"idType":"CIN","idNumber":"CL200001",
                   "collectionAddress":"5 rue du Client","cityCode":"MAR",
                   "destination":{"agencyName":"Agence Maârif","cityCode":"CAS"},"deliveryMode":"AGENCY",
                   "moreThan20Kg":false}],
                 "cash":55}""".formatted(id)))
                .andExpect(jsonPath("$.toBringBack[*].trackingNumber", contains(parcel)))
                .andExpect(jsonPath("$.toBringBack[0].weightKg").value(3))
                .andExpect(jsonPath("$.toBringBack[0].cash").value(55));

        receiveCollections(MARRAKECH, MOTORBIKE, "55", parcel).andExpect(status().isNoContent());
        cancelCollection(SARA, id).andExpect(status().isOk());
        getAs(MOUNIR, DRIVER_COLLECTIONS).andExpect(content().string("""
                {"planned":[],"toBringBack":[],"cash":0.00}"""));
    }

    @Test
    void idNumber_isOnlyShownForAPlannedVisit() throws Exception {
        String id = givenCollection(MOTORBIKE);
        collect(MOUNIR, id, "3", "55").andExpect(status().isOk())
                .andExpect(content().string(not(containsString("200001"))));

        getAs(MOUNIR, DRIVER_COLLECTIONS).andExpect(content().string(not(containsString("200001"))));
        getAs(MARRAKECH, CITY_COLLECTIONS).andExpect(content().string(not(containsString("200001"))));
        assertThat(outboxEventRepository.findAll()).extracting(OutboxEvent::getPayload).hasSize(2)
                .noneMatch(payload -> payload.contains("200001") || payload.contains("Omar")
                        || payload.contains("Hind") || payload.contains("rue"));
    }

    @Test
    void anotherDriver_doesNotSeeTheVisit() throws Exception {
        String id = givenCollection(MOTORBIKE);

        getAs(MINA, DRIVER_COLLECTIONS).andExpect(jsonPath("$.planned", empty()));
        quoteCollection(MINA, id, "3").andExpect(status().isNotFound());
        collect(MINA, id, "3", "55").andExpect(status().isNotFound());
        failVisit(MINA, id, "NO_ANSWER").andExpect(status().isNotFound());
        collectedParcel(id);
        collect(MINA, id, "3", "55").andExpect(status().isNotFound());
    }

    // --- quote ---

    @Test
    void quote_hasTheDetailsOfThePrice_andSavesNothing() throws Exception {
        String id = givenCollection(MOTORBIKE);

        quoteCollection(MOUNIR, id, "12").andExpect(status().isOk()).andExpect(content().json("""
                {"distanceKm":285,
                 "price":{"base":25,"distance":10,"extraWeight":21,"homeDelivery":0,"homeCollection":20,"total":76},
                 "expectedDeliveryDate":"2026-12-25"}"""));

        assertCollection(id, "PLANNED", null);
        assertThat(shipmentRepository.count()).isZero();
        quoteCollection(MOUNIR, id, "0").andExpect(status().isBadRequest());
        cancelCollection(SARA, id).andExpect(status().isOk());
        quoteCollection(MOUNIR, id, "3").andExpect(status().isConflict());
    }

    // --- collect ---

    @Test
    void collectedParcel_becomesAShipmentOnTheRoad() throws Exception {
        String id = recordedCollection(collectionBody(
                UUID.randomUUID(), MAARIF, "HOME", "12 rue des Tests", "2026-12-24", "MORNING", false));
        giveCollections(MARRAKECH, MOTORBIKE, id).andExpect(status().isNoContent());

        String parcel = trackingNumber(collect(MOUNIR, id, "12", "96").andExpect(status().isOk())
                .andExpect(content().json("""
                        {"weightKg":12,"expectedDeliveryDate":"2026-12-26",
                         "price":{"base":25,"distance":10,"extraWeight":21,"homeDelivery":20,"homeCollection":20,
                                  "total":96}}""")));

        assertPlace(parcel, "CREATED", "ON_ROAD", "MAR");
        assertThat(history(parcel)).containsExactly("CREATED HOME - MAR");
        assertThat(jdbcTemplate.queryForMap("SELECT * FROM shipment_status_history"))
                .containsEntry("changed_by_id", MOTORBIKE).containsEntry("changed_by_name", "Mounir Motorbike");
        assertThat(shipment(parcel))
                .containsEntry("request_id", UUID.fromString(id))
                .containsEntry("origin_agency_id", GUELIZ)
                .containsEntry("customer_id", CUSTOMER_ID)
                .containsEntry("sender_name", "Omar Client")
                .containsEntry("sender_phone", "+212600000002")
                .containsEntry("sender_email", "client@example.com")
                .containsEntry("recipient_name", "Hind Recipient")
                .containsEntry("street_address", "12 rue des Tests")
                .containsEntry("created_by_id", MOTORBIKE);
        assertThat(collection(id)).containsEntry("state", "COLLECTED").containsEntry("tracking_number", parcel);
        assertThat(payload("SHIPMENT_CREATED")).contains("\"trackingNumber\":\"" + parcel + "\"",
                "\"newStatus\":\"CREATED\"", "\"placeType\":\"HOME\"", "\"cityCode\":\"MAR\"",
                "\"changedByName\":\"Mounir Motorbike\"");
        assertThat(payload("SHIPMENT_CASH")).contains("\"type\":\"COLLECTED_AT_HOME\"", "\"amount\":96.00",
                "\"agencyId\":\"" + GUELIZ + "\"", "\"agentId\":\"" + MOTORBIKE + "\"",
                "\"agentName\":\"Mounir Motorbike\"");
        readAs(SARA, parcel).andExpect(jsonPath("$.allowedActions", empty()))
                .andExpect(jsonPath("$.cancelRefund").value(nullValue()));
        cancel(SARA, parcel, "96").andExpect(status().isConflict());
    }

    @Test
    void driverWhoTapsTwice_getsTheFirstShipment() throws Exception {
        String id = givenCollection(MOTORBIKE);
        String parcel = collectedParcel(id);

        assertThat(collectedParcel(id)).isEqualTo(parcel);
        receiveCollections(MARRAKECH, MOTORBIKE, "55", parcel).andExpect(status().isNoContent());
        assertThat(collectedParcel(id)).isEqualTo(parcel);

        assertThat(shipmentRepository.count()).isEqualTo(1);
        assertThat(cashEvents(parcel)).containsExactly("COLLECTED_AT_HOME 55.00");
    }

    @Test
    void wrongCash_createsNothing() throws Exception {
        String id = givenCollection(MOTORBIKE);

        collect(MOUNIR, id, "3", "35").andExpect(status().isConflict())
                .andExpect(jsonPath("$.expectedAmount").value(55));

        assertNothingCollected(id);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"idChecked\":false,\"weightKg\":3,\"cashReceived\":55}",
            "{\"weightKg\":3,\"cashReceived\":55}",
            "{\"idChecked\":true,\"cashReceived\":55}",
            "{\"idChecked\":true,\"weightKg\":3}",
            "{\"idChecked\":true,\"weightKg\":101,\"cashReceived\":55}"})
    void invalidCollect_isRefused(String body) throws Exception {
        String id = givenCollection(MOTORBIKE);

        sendAs(MOUNIR, DRIVER_COLLECTIONS + "/" + id + "/collect", body).andExpect(status().isBadRequest());

        assertNothingCollected(id);
    }

    @Test
    void maximumWeight_dependsOnTheTypeOfDriver() throws Exception {
        String id = givenCollection(MOTORBIKE);
        quoteCollection(MOUNIR, id, "20.01").andExpect(status().isConflict());
        collect(MOUNIR, id, "20.01", "103").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The parcel is too heavy for you"));
        assertNothingCollected(id);
        collect(MOUNIR, id, "20", "100").andExpect(status().isOk());

        collect(VERA, givenCollection(VAN), "100", "340").andExpect(status().isOk());
    }

    @Test
    void failureOfTheTransaction_savesNothing() throws Exception {
        String id = givenCollection(MOTORBIKE);
        doThrow(new IllegalStateException("outbox")).when(shipmentOutbox).addCash(any(), any(), any(), any());

        collect(MOUNIR, id, "3", "55").andExpect(status().isInternalServerError());

        assertNothingCollected(id);
    }

    @Test
    void networkProblem_createsNothing() throws Exception {
        String id = givenCollection(MOTORBIKE);
        when(networkClient.getDistance("MAR", "CAS")).thenThrow(answer(503, NetworkClient.class, "network"));
        collect(MOUNIR, id, "3", "55").andExpect(status().isServiceUnavailable());
        when(networkClient.getAgency(MAARIF)).thenReturn(
                new AgencyResponse(MAARIF, "Agence Maârif", "CAS", "1 rue du Test", "+212500000001", false));
        collect(MOUNIR, id, "3", "55").andExpect(status().isBadRequest());

        assertNothingCollected(id);
    }

    @Test
    void trackingNumberAlreadyUsed_isReplaced() throws Exception {
        String used = createdTrackingNumber();
        String id = givenCollection(MOTORBIKE);
        doReturn(used).doReturn("TF-20261223-0000000A").when(trackingNumberGenerator).generate();

        assertThat(collectedParcel(id)).isEqualTo("TF-20261223-0000000A");

        assertThat(collection(id)).containsEntry("tracking_number", "TF-20261223-0000000A");
    }

    // --- failed visit ---

    @ParameterizedTest
    @ValueSource(strings = {"NOBODY_HOME", "NO_ANSWER"})
    void missedVisit_isToCallAgain_thenClosedAtTheSecondOne(String reason) throws Exception {
        String id = givenCollection(MOTORBIKE);
        assertFailed(id, reason, "TO_CALL_AGAIN", null, 1);
        failVisit(MOUNIR, id, reason).andExpect(status().isConflict());
        collect(MOUNIR, id, "3", "55").andExpect(status().isConflict());
        giveCollections(MARRAKECH, MOTORBIKE, id).andExpect(status().isConflict());
        getAs(MOUNIR, DRIVER_COLLECTIONS).andExpect(jsonPath("$.planned", empty()));

        planVisit(SARA, id, "2026-12-26", "MORNING").andExpect(status().isOk());
        giveCollections(MARRAKECH, MOTORBIKE, id).andExpect(status().isNoContent());
        assertFailed(id, reason, "CLOSED", "NOT_HOME", 2);

        planVisit(SARA, id, "2026-12-28", "MORNING").andExpect(status().isConflict());
    }

    @ParameterizedTest
    @CsvSource({"SENDER_REFUSES, SENDER_REFUSED", "ID_MISMATCH, ID_MISMATCH"})
    void refusal_closesTheRequest(String reason, String closingReason) throws Exception {
        String id = givenCollection(MOTORBIKE);

        assertFailed(id, reason, "CLOSED", closingReason, 0);

        assertCollection(id, "CLOSED", closingReason);
        collect(MOUNIR, id, "3", "55").andExpect(status().isConflict());
        assertThat(outboxEventRepository.count()).isZero();
    }

    @Test
    void tooHeavy_leavesTheVisitToAVan() throws Exception {
        String id = givenCollection(MOTORBIKE);

        assertFailed(id, "TOO_HEAVY", "PLANNED", null, 0);

        assertThat(collection(id)).containsEntry("driver_id", null).containsEntry("more_than_20_kg", true);
        getAs(MARRAKECH, CITY_COLLECTIONS).andExpect(jsonPath("$.toGive[*].id", contains(id)));
        giveCollections(MARRAKECH, MOTORBIKE, id).andExpect(status().isConflict());
        giveCollections(MARRAKECH, VAN, id).andExpect(status().isNoContent());
        failVisit(VERA, id, "TOO_HEAVY").andExpect(status().isBadRequest());
        assertThat(collection(id)).containsEntry("driver_id", VAN).containsEntry("state", "PLANNED");
        failVisit(VERA, id, "OTHER").andExpect(status().isBadRequest());
    }

    // --- after the warehouse ---

    @Test
    void parcelCanceledAtTheWarehouse_isRefundedWithoutTheCollection() throws Exception {
        String light = collectedParcel(givenCollection(MOTORBIKE));
        String heavy = trackingNumber(collect(MOUNIR, givenCollection(MOTORBIKE), "12", "76"));
        receiveCollections(MARRAKECH, MOTORBIKE, "131", light, heavy).andExpect(status().isNoContent());

        // 55 - 20 for the collection - 20 for the cancel
        readAs(SARA, light).andExpect(jsonPath("$.cancelRefund").value(15));
        cancel(SARA, light, "35").andExpect(status().isConflict()).andExpect(jsonPath("$.expectedAmount").value(15));
        cancel(SARA, light, "15").andExpect(status().isOk());
        cancel(SARA, heavy, "36").andExpect(status().isOk());

        bringTo(MARRAKECH, SARA, "17:00", light, heavy);
        giveBack(SARA, light, "15").andExpect(status().isOk());
        assertThat(cashEvents(light)).containsExactlyInAnyOrder("COLLECTED_AT_HOME 55.00", "REFUND 15.00");
    }

    @Test
    void refund_isNeverBelowZero() throws Exception {
        String parcel = collectedParcel(givenCollection(MOTORBIKE));
        receiveCollections(MARRAKECH, MOTORBIKE, "55", parcel).andExpect(status().isNoContent());
        doReturn(new BigDecimal("40")).when(pricingProperties).warehouseCancelFee();

        readAs(SARA, parcel).andExpect(jsonPath("$.cancelRefund").value(0));
    }

    /** After the warehouse there is no special case: the parcel goes to its recipient, or back for the same fee. */
    @Test
    void parcelNotCollectedByItsRecipient_comesBackForTheUsualFee() throws Exception {
        String parcel = collectedParcel(givenCollection(MOTORBIKE));
        receiveCollections(MARRAKECH, MOTORBIKE, "55", parcel).andExpect(status().isNoContent());
        String trip = startedTrip(MARRAKECH, "CAS", parcel);
        confirm(CASABLANCA, trip, parcel).andExpect(status().isNoContent());
        bringTo(CASABLANCA, AGENT_OF_MAARIF, "17:00", parcel);
        assertPlace(parcel, "READY_TO_COLLECT", "AGENCY", "CAS");

        clock.forward(Duration.ofDays(16));
        act(AGENT_OF_MAARIF, parcel, "send-back").andExpect(status().isOk())
                .andExpect(jsonPath("$.settlement.amount").value(35));
    }

    @Test
    void oldShipmentWithoutHomeCollection_isRead() throws Exception {
        String parcel = parcel(MAARIF);
        jdbcTemplate.update("UPDATE shipment SET price_home_collection = NULL WHERE tracking_number = ?", parcel);

        readAs(SARA, parcel).andExpect(status().isOk())
                .andExpect(jsonPath("$.price.homeCollection").value(0))
                .andExpect(jsonPath("$.price.total").value(35));
        collectAt(MARRAKECH, SARA, "12:00", parcel);
        cancel(SARA, parcel, "15").andExpect(status().isOk());
    }

    // --- personal data ---

    @Test
    void logs_haveNoPersonalData(CapturedOutput output) throws Exception {
        String missed = givenCollection(MOTORBIKE);
        failVisit(MOUNIR, missed, "NO_ANSWER").andExpect(status().isOk());
        planVisit(SARA, missed, "2026-12-26", "MORNING").andExpect(status().isOk());
        cancelCollection(SARA, missed).andExpect(status().isOk());
        String parcel = collectedParcel(givenCollection(MOTORBIKE));
        receiveCollections(MARRAKECH, MOTORBIKE, "55", parcel).andExpect(status().isNoContent());
        recordCollection(SARA, collectionBody(UUID.randomUUID()).replace("0611111111", "phone of Hind"))
                .andExpect(status().isBadRequest());

        assertThat(output).contains("Collection recorded: ", "Shipment created: " + parcel);
        assertThat(output.toString().toLowerCase()).doesNotContain(
                "200001", "omar", "hind", "mounir", "sara agent", "driss", "0600000002", "0611111111", "@example.com", "rue du");
    }

    private void assertFailed(String id, String reason, String next, String closingReason, int missedVisits)
            throws Exception {
        failVisit(MOUNIR, id, reason).andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value(next))
                .andExpect(jsonPath("$.closingReason").value(closingReason))
                .andExpect(jsonPath("$.missedVisits").value(missedVisits));
    }

    private void assertNothingCollected(String id) {
        assertCollection(id, "PLANNED", null);
        assertThat(shipmentRepository.count()).isZero();
        assertThat(outboxEventRepository.count()).isZero();
    }

    private String payload(String eventType) {
        return outboxEventRepository.findAll().stream()
                .filter(event -> event.getEventType().equals(eventType))
                .map(OutboxEvent::getPayload)
                .findFirst().orElseThrow();
    }
}
