package com.TrackFlow.shipment;

import org.junit.jupiter.api.Test;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Complete paths of a home delivery, with its statuses, its history, its events and its tries. */
class HomeDeliveryPathTest extends HomeDeliveryIntegrationTest {

    @Test
    void deliveredAtTheFirstTry_toTheRecipient() throws Exception {
        String parcel = homeParcelInCasablanca();

        giveHome(CASABLANCA, MOTORBIKE, parcel).andExpect(status().isNoContent());
        assertPlace(parcel, "AT_DESTINATION_WAREHOUSE", "WAREHOUSE", "CAS");
        take(MOUNIR, parcel).andExpect(status().isNoContent());
        assertPlace(parcel, "OUT_FOR_DELIVERY", "ON_ROAD", "CAS");
        clock.forward(Duration.ofMinutes(30));
        deliver(MOUNIR, parcel, "{\"receivedBy\":\"RECIPIENT\",\"name\":\"Ignored\"}").andExpect(status().isNoContent());
        assertPlace(parcel, "DELIVERED", "HOME", "CAS");

        assertThat(history(parcel)).containsExactlyInAnyOrder(
                "RECEIVED_AT_AGENCY AGENCY Agence Guéliz MAR",
                "AT_ORIGIN_WAREHOUSE WAREHOUSE - MAR",
                "IN_TRANSIT ROAD - CAS",
                "AT_DESTINATION_WAREHOUSE WAREHOUSE - CAS",
                "OUT_FOR_DELIVERY ROAD - CAS",
                "DELIVERED HOME - CAS");
        assertThat(statusEvents(parcel)).isEqualTo(5);
        readAs(SARA, parcel).andExpect(jsonPath("$.allowedActions", empty()))
                .andExpect(jsonPath("$.tries", hasSize(1)))
                .andExpect(content().json("""
                        {"tries":[{"driverName":"Mounir Motorbike","takenAt":"2026-12-23T14:01:00Z",
                                   "finishedAt":"2026-12-23T14:31:00Z","result":"DELIVERED","reason":null,
                                   "receivedBy":"RECIPIENT","receivedByName":"Hind Recipient"}]}"""));
        deliver(MOUNIR, parcel).andExpect(status().isConflict());
    }

    @Test
    void deliveredToAnotherPerson() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        goOut(MARRAKECH, parcel);

        deliver(MOUNIR, parcel, "{\"receivedBy\":\"OTHER\",\"name\":\" Nora Neighbour \"}")
                .andExpect(status().isNoContent());

        assertPlace(parcel, "DELIVERED", "HOME", "MAR");
        readAs(SARA, parcel).andExpect(jsonPath("$.tries[0].receivedBy").value("OTHER"))
                .andExpect(jsonPath("$.tries[0].receivedByName").value("Nora Neighbour"));
        mockMvc.perform(get("/v1/api/shipment/client/" + parcel).with(customer(CUSTOMER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(content().string(not(containsString("Nora"))))
                .andExpect(content().string(not(containsString("Mounir"))))
                .andExpect(jsonPath("$.tries").doesNotExist());
    }

    @Test
    void failedTwice_thenDelivered() throws Exception {
        String parcel = homeParcelInTheWarehouse();

        goOut(MARRAKECH, parcel);
        fail(MOUNIR, parcel, "ABSENT").andExpect(status().isOk()).andExpect(content().json(
                "{\"trackingNumber\":\"%s\",\"weightKg\":3,\"reason\":\"ABSENT\",\"next\":\"TRY_AGAIN\"}".formatted(parcel)));
        assertPlace(parcel, "DELIVERY_FAILED", "ON_ROAD", "MAR");
        confirmHome(MARRAKECH, MOTORBIKE, parcel).andExpect(status().isNoContent());
        assertPlace(parcel, "AT_DESTINATION_WAREHOUSE", "WAREHOUSE", "MAR");
        failedTry(MARRAKECH, parcel, "NO_PHONE_ANSWER", "TRY_AGAIN");
        goOut(MARRAKECH, parcel);
        getAs(MOUNIR, DELIVERIES).andExpect(jsonPath("$.toDeliver[0].tryNumber").value(3));
        deliver(MOUNIR, parcel).andExpect(status().isNoContent());

        assertThat(shipment(parcel)).containsEntry("failed_tries", 2).containsEntry("goes_to_agency", false);
        assertThat(reasons(parcel)).containsExactlyInAnyOrder("ABSENT", "NO_PHONE_ANSWER");
        assertThat(outboxEventRepository.findAll()).anySatisfy(event -> assertThat(event.getPayload()).contains(
                        "\"newStatus\":\"DELIVERY_FAILED\"", "\"placeType\":\"HOME\"", "\"place\":null",
                        "\"cityCode\":\"MAR\"", "\"failureReason\":\"ABSENT\""))
                .anySatisfy(event -> assertThat(event.getPayload())
                        .contains("\"newStatus\":\"DELIVERED\"", "\"failureReason\":null"));
        readAs(SARA, parcel)
                .andExpect(jsonPath("$.tries[*].result", contains("FAILED", "FAILED", "DELIVERED")))
                .andExpect(jsonPath("$.tries[*].reason", contains("ABSENT", "NO_PHONE_ANSWER", null)));
    }

    @Test
    void failedThreeTimes_goesToTheAgency_untilItIsHandedOver() throws Exception {
        String parcel = homeParcelInCasablanca();
        String price = shipment(parcel).get("total_price") + "";
        failedTry(CASABLANCA, parcel, "ABSENT", "TRY_AGAIN");
        failedTry(CASABLANCA, parcel, "NO_PHONE_ANSWER", "TRY_AGAIN");
        failedTry(CASABLANCA, parcel, "ABSENT", "AGENCY");

        assertGoesToTheAgency(CASABLANCA, parcel, 3);
        bringTo(CASABLANCA, AGENT_OF_MAARIF, "17:00", parcel);
        assertPlace(parcel, "READY_TO_COLLECT", "AGENCY", "CAS");
        readAs(AGENT_OF_MAARIF, parcel).andExpect(jsonPath("$.lastDayToCollect").value("2027-01-07"))
                .andExpect(jsonPath("$.deliveryMode").value("HOME"))
                .andExpect(jsonPath("$.tries", hasSize(3)));
        act(AGENT_OF_MAARIF, parcel, "hand-over").andExpect(status().isOk());

        assertPlace(parcel, "DELIVERED", "AGENCY", "CAS");
        assertThat(shipment(parcel).get("total_price") + "").isEqualTo(price);
    }

    @Test
    void prefersTheAgency_doesNotCount_andGoesToTheAgency() throws Exception {
        String parcel = homeParcelInTheWarehouse();

        failedTry(MARRAKECH, parcel, "PREFERS_AGENCY", "AGENCY");

        assertGoesToTheAgency(MARRAKECH, parcel, 0);
        bringTo(MARRAKECH, AGENT_OF_DAOUDIATE, "17:00", parcel);
        assertPlace(parcel, "READY_TO_COLLECT", "AGENCY", "MAR");
    }

    @Test
    void refusedInAnotherCity_returnsToItsSender() throws Exception {
        String parcel = homeParcelInCasablanca();

        goOut(CASABLANCA, parcel);
        fail(MOUNIR, parcel, "REFUSED").andExpect(jsonPath("$.next").value("SENDER"));
        getAs(CASABLANCA, HOMES + "/returns")
                .andExpect(jsonPath("$[0].parcels[0].nextStep.type").value("TRIP"))
                .andExpect(jsonPath("$[0].parcels[0].nextStep.cityCode").value("MAR"))
                .andExpect(jsonPath("$[0].parcels[0].nextStep.agencyName").value("Agence Guéliz"));
        confirmHome(CASABLANCA, MOTORBIKE, parcel).andExpect(status().isNoContent());
        assertPlace(parcel, "RETURNING", "WAREHOUSE", "CAS");
        assertThat(history(parcel)).contains("DELIVERY_FAILED HOME - CAS", "RETURNING WAREHOUSE - CAS");

        String trip = startedTrip(CASABLANCA, "MAR", parcel);
        confirm(MARRAKECH, trip, parcel).andExpect(status().isNoContent());
        assertGivenBackToTheSender(parcel, "35");
        assertThat(shipment(parcel)).containsEntry("failed_tries", 0);
    }

    @Test
    void refusedInTheSameCity_returnsToItsSender() throws Exception {
        String parcel = homeParcelInTheWarehouse();

        failedTry(MARRAKECH, parcel, "REFUSED", "SENDER");

        assertPlace(parcel, "RETURNING", "WAREHOUSE", "MAR");
        assertGivenBackToTheSender(parcel, "25");
    }

    @Test
    void wrongAddress_mustBeCorrectedBeforeTheNextTry() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        failedTry(MARRAKECH, parcel, "WRONG_ADDRESS", "TRY_AGAIN");
        getAs(MARRAKECH, HOMES).andExpect(jsonPath("$.toGive[0].addressToCorrect").value(true))
                .andExpect(jsonPath("$.toGive[0].lastFailureReason").value("WRONG_ADDRESS"))
                .andExpect(jsonPath("$.toGive[0].failedTries").value(1));
        giveHome(MARRAKECH, MOTORBIKE, parcel).andExpect(status().isConflict())
                .andExpect(jsonPath("$.trackingNumbers", contains(parcel)));

        correctAddress(MARRAKECH, parcel, "{\"streetAddress\":\" 14 rue Neuve \"}").andExpect(status().isNoContent());

        assertThat(shipment(parcel)).containsEntry("street_address", "14 rue Neuve")
                .containsEntry("address_to_correct", false)
                .containsEntry("address_corrected_by_name", "Driss Dispatcher")
                .doesNotContainEntry("address_corrected_at", null)
                .doesNotContainEntry("address_corrected_by_id", null);
        goOut(MARRAKECH, parcel);
        getAs(MOUNIR, DELIVERIES).andExpect(jsonPath("$.toDeliver[0].streetAddress").value("14 rue Neuve"));
        deliver(MOUNIR, parcel).andExpect(status().isNoContent());
    }

    @Test
    void notAttempted_doesNotCount() throws Exception {
        String parcel = homeParcelInTheWarehouse();

        for (int i = 0; i < 4; i++) {
            failedTry(MARRAKECH, parcel, "NOT_ATTEMPTED", "TRY_AGAIN");
        }

        assertThat(shipment(parcel)).containsEntry("failed_tries", 0).containsEntry("goes_to_agency", false);
        goOut(MARRAKECH, parcel);
        getAs(MOUNIR, DELIVERIES).andExpect(jsonPath("$.toDeliver[0].tryNumber").value(1));
    }

    @Test
    void thirdFailureWithAWrongAddress_goesToTheAgency_withoutAddressToCorrect() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        failedTry(MARRAKECH, parcel, "ABSENT", "TRY_AGAIN");
        failedTry(MARRAKECH, parcel, "ABSENT", "TRY_AGAIN");
        failedTry(MARRAKECH, parcel, "WRONG_ADDRESS", "AGENCY");

        assertThat(shipment(parcel)).containsEntry("address_to_correct", false);
        assertGoesToTheAgency(MARRAKECH, parcel, 3);
        correctAddress(MARRAKECH, parcel, "{\"streetAddress\":\"14 rue Neuve\"}").andExpect(status().isConflict());
    }

    @Test
    void agentSees_whatTheParcelWaitsFor() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        assertAgentSees(parcel, false, false);

        failedTry(MARRAKECH, parcel, "WRONG_ADDRESS", "TRY_AGAIN");
        assertAgentSees(parcel, true, false);

        correctAddress(MARRAKECH, parcel, "{\"streetAddress\":\"14 rue Neuve\"}").andExpect(status().isNoContent());
        assertAgentSees(parcel, false, false);

        failedTry(MARRAKECH, parcel, "PREFERS_AGENCY", "AGENCY");
        assertAgentSees(parcel, false, true);
    }

    @Test
    void canceledWhileGiven_closesTheTry() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        giveHome(MARRAKECH, MOTORBIKE, parcel).andExpect(status().isNoContent());

        cancel(SARA, parcel, "25").andExpect(status().isOk()).andExpect(jsonPath("$.tries", empty()));

        take(MOUNIR, parcel).andExpect(status().isConflict()).andExpect(jsonPath("$.trackingNumbers", contains(parcel)));
        getAs(MOUNIR, DELIVERIES).andExpect(jsonPath("$.toTake", empty()));
        getAs(MARRAKECH, HOMES).andExpect(jsonPath("$.toGive", empty())).andExpect(jsonPath("$.given", empty()));
        assertPlace(parcel, "CANCELED", "WAREHOUSE", "MAR");
        bringTo(MARRAKECH, SARA, "17:00", parcel);
    }

    @Test
    void cancelIsRefused_whenTheDriverHasTheParcel() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        goOut(MARRAKECH, parcel);

        cancel(SARA, parcel, "25").andExpect(status().isConflict());

        deliver(MOUNIR, parcel).andExpect(status().isNoContent());
    }

    private void assertAgentSees(String parcel, boolean addressToCorrect, boolean goesToAgency) throws Exception {
        readAs(SARA, parcel).andExpect(jsonPath("$.addressToCorrect").value(addressToCorrect))
                .andExpect(jsonPath("$.goesToAgency").value(goesToAgency));
    }

    private void assertGoesToTheAgency(JwtRequestPostProcessor dispatcher, String parcel, int failedTries)
            throws Exception {
        assertPlace(parcel, "AT_DESTINATION_WAREHOUSE", "WAREHOUSE", dispatcher == CASABLANCA ? "CAS" : "MAR");
        assertThat(shipment(parcel)).containsEntry("failed_tries", failedTries)
                .containsEntry("goes_to_agency", true)
                .containsEntry("delivery_mode", "HOME");
        getAs(dispatcher, HOMES).andExpect(jsonPath("$.toGive", empty()));
        giveHome(dispatcher, MOTORBIKE, parcel).andExpect(status().isConflict());
    }

    /** The parcel is at the warehouse of Marrakech. The home delivery is not part of the return fee. */
    private void assertGivenBackToTheSender(String parcel, String returnFee) throws Exception {
        bringTo(MARRAKECH, SARA, "17:00", parcel);
        assertPlace(parcel, "RETURNED", "AGENCY", "MAR");
        giveBack(SARA, parcel, returnFee).andExpect(status().isOk());
        assertThat(cashEvents(parcel)).contains("RETURN_FEE " + returnFee + ".00").hasSize(2);
    }

    private List<String> reasons(String parcel) {
        return jdbcTemplate.queryForList("""
                SELECT failure_reason FROM shipment_status_history
                WHERE shipment_id = ? AND failure_reason IS NOT NULL""", String.class, parcel);
    }
}
