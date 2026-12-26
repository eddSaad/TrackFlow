package com.TrackFlow.shipment;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Complete paths of a parcel, with its statuses, its history and its events. */
class ParcelPathTest extends TransportIntegrationTest {

    @Test
    void betweenTwoCities_untilTheRecipient() throws Exception {
        String parcel = parcel(MAARIF);

        String round = startedRound(MARRAKECH, "12:00");
        give(SARA, round, parcel).andExpect(status().isNoContent());
        assertPlace(parcel, "RECEIVED_AT_AGENCY", "ON_ROAD", "MAR");
        confirm(MARRAKECH, round, parcel).andExpect(status().isNoContent());
        assertPlace(parcel, "AT_ORIGIN_WAREHOUSE", "WAREHOUSE", "MAR");

        String trip = startedTrip(MARRAKECH, "CAS", parcel);
        assertPlace(parcel, "IN_TRANSIT", "ON_ROAD", "CAS");
        confirm(CASABLANCA, trip, parcel).andExpect(status().isNoContent());
        assertPlace(parcel, "AT_DESTINATION_WAREHOUSE", "WAREHOUSE", "CAS");

        startedRound(CASABLANCA, "12:00");
        assertPlace(parcel, "AT_DESTINATION_WAREHOUSE", "ON_ROAD", "CAS");
        receive(AGENT_OF_MAARIF, parcel).andExpect(status().isNoContent());
        assertPlace(parcel, "READY_TO_COLLECT", "AGENCY", "CAS");

        readAs(AGENT_OF_MAARIF, parcel)
                .andExpect(jsonPath("$.lastDayToCollect").value("2027-01-07"))
                .andExpect(jsonPath("$.allowedActions", contains("HAND_OVER", "ADD_CALL")));
        act(AGENT_OF_MAARIF, parcel, "hand-over").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.allowedActions", empty()));

        assertThat(history(parcel)).containsExactlyInAnyOrder(
                "RECEIVED_AT_AGENCY AGENCY Agence Guéliz MAR",
                "AT_ORIGIN_WAREHOUSE WAREHOUSE - MAR",
                "IN_TRANSIT ROAD - CAS",
                "AT_DESTINATION_WAREHOUSE WAREHOUSE - CAS",
                "READY_TO_COLLECT AGENCY Agence Maârif CAS",
                "DELIVERED AGENCY Agence Maârif CAS");
        assertThat(statusEvents(parcel)).isEqualTo(5);
        assertThat(outboxEventRepository.findAll()).anySatisfy(event -> assertThat(event.getPayload())
                .contains("\"newStatus\":\"IN_TRANSIT\"", "\"placeType\":\"ROAD\"", "\"place\":null", "\"cityCode\":\"CAS\""));
    }

    @Test
    void sameCity_withoutTrip() throws Exception {
        String parcel = parcel(DAOUDIATE);
        collectAt(MARRAKECH, SARA, "12:00", parcel);
        getAs(MARRAKECH, DISPATCH_API + "/trips").andExpect(jsonPath("$.destinations", empty()));

        bringTo(MARRAKECH, AGENT_OF_DAOUDIATE, "17:00", parcel);
        act(AGENT_OF_DAOUDIATE, parcel, "hand-over").andExpect(status().isOk());

        assertThat(history(parcel)).containsExactlyInAnyOrder(
                "RECEIVED_AT_AGENCY AGENCY Agence Guéliz MAR",
                "AT_ORIGIN_WAREHOUSE WAREHOUSE - MAR",
                "READY_TO_COLLECT AGENCY Agence Daoudiate MAR",
                "DELIVERED AGENCY Agence Daoudiate MAR");
    }

    @Test
    void afterTheLastDay_theParcelReturnsToItsSender() throws Exception {
        String parcel = parcel(MAARIF);
        moveToMaarif(parcel);

        clock.set(LocalDateTime.of(2027, 1, 7, 23, 0));
        act(AGENT_OF_MAARIF, parcel, "send-back").andExpect(status().isConflict());

        clock.set(LocalDateTime.of(2027, 1, 8, 9, 0));
        readAs(AGENT_OF_MAARIF, parcel)
                .andExpect(jsonPath("$.allowedActions", contains("HAND_OVER", "SEND_BACK", "ADD_CALL")));
        act(AGENT_OF_MAARIF, parcel, "send-back").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNING"));

        collectAt(CASABLANCA, AGENT_OF_MAARIF, "12:00", parcel);
        assertPlace(parcel, "RETURNING", "WAREHOUSE", "CAS");
        String trip = startedTrip(CASABLANCA, "MAR", parcel);
        assertPlace(parcel, "RETURNING", "ON_ROAD", "MAR");
        confirm(MARRAKECH, trip, parcel).andExpect(status().isNoContent());
        bringTo(MARRAKECH, SARA, "12:00", parcel);
        assertPlace(parcel, "RETURNED", "AGENCY", "MAR");

        getAs(SARA, DESK_API).andExpect(jsonPath("$.giveBack[0].reason").value("RETURN"))
                .andExpect(jsonPath("$.giveBack[0].settlement.type").value("RETURN_FEE"))
                .andExpect(jsonPath("$.giveBack[0].settlement.amount").value(35));
        giveBack(AGENT_OF_MAARIF, parcel, "35").andExpect(status().isForbidden());
        giveBack(SARA, parcel, "35").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNED"))
                .andExpect(jsonPath("$.givenBackAt").value("2027-01-08T09:00:00Z"))
                .andExpect(jsonPath("$.allowedActions", empty()));
        giveBack(SARA, parcel, "35").andExpect(status().isConflict());
        getAs(SARA, DESK_API).andExpect(jsonPath("$.giveBack", empty()));

        // The return on the road and in the warehouses changes the location only
        assertThat(history(parcel)).hasSize(7).contains(
                "RETURNING AGENCY Agence Maârif CAS", "RETURNED AGENCY Agence Guéliz MAR");
        assertThat(statusEvents(parcel)).isEqualTo(6);
        assertThat(jdbcTemplate.queryForMap("SELECT * FROM shipment"))
                .containsEntry("given_back_by_name", "Sara Agent");
    }

    @Test
    void canceledAtTheOriginWarehouse_goesBackToItsAgency() throws Exception {
        String parcel = parcel(MAARIF);
        collectAt(MARRAKECH, SARA, "12:00", parcel);
        cancel(SARA, parcel, "15").andExpect(status().isOk())
                .andExpect(jsonPath("$.allowedActions", empty()));
        assertPlace(parcel, "CANCELED", "WAREHOUSE", "MAR");

        bringTo(MARRAKECH, SARA, "17:00", parcel);

        assertPlace(parcel, "CANCELED", "AGENCY", "MAR");
        assertThat(history(parcel)).hasSize(3);
        readAs(SARA, parcel)
                .andExpect(jsonPath("$.lastDayToCollect").value(nullValue()))
                .andExpect(jsonPath("$.allowedActions", contains("GIVE_BACK")));
        giveBack(SARA, parcel, "15").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELED"));
    }

    @Test
    void homeDelivery_stopsAtTheWarehouseOfItsCity() throws Exception {
        String parcel = trackingNumber(create(SARA, homeDeliveryBody(UUID.randomUUID())));
        collectAt(MARRAKECH, SARA, "12:00", parcel);
        String trip = startedTrip(MARRAKECH, "CAS", parcel);
        getAs(CASABLANCA, DISPATCH_API + "/arrivals")
                .andExpect(jsonPath("$[0].parcels[0].nextStep.type").value("HOME_DELIVERY"));
        confirm(CASABLANCA, trip, parcel).andExpect(status().isNoContent());

        startRound(CASABLANCA, "12:00", VAN).andExpect(status().isCreated())
                .andExpect(jsonPath("$.agencies", hasSize(0)));

        assertPlace(parcel, "AT_DESTINATION_WAREHOUSE", "WAREHOUSE", "CAS");
        startTrip(CASABLANCA, "MAR", TRUCK, parcel).andExpect(status().isConflict());
    }
}
