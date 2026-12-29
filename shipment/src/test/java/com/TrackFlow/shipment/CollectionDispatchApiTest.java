package com.TrackFlow.shipment;

import com.TrackFlow.shipment.clients.IdentityClient;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The dispatcher gives the visits to the drivers, then receives the parcels and the cash. */
class CollectionDispatchApiTest extends CollectionIntegrationTest {

    // --- list ---

    @Test
    void visits_areSortedByDayThenHalfDay_andLateWhenTheHalfDayIsOver() throws Exception {
        String afternoon = recordedCollection(body("2026-12-24", "AFTERNOON", false));
        String morning = recordedCollection(body("2026-12-24", "MORNING", true));
        String today = recordedCollection(body("2026-12-23", "AFTERNOON", false));
        giveCollections(MARRAKECH, VAN, today).andExpect(status().isNoContent());

        getAs(MARRAKECH, CITY_COLLECTIONS).andExpect(status().isOk())
                .andExpect(jsonPath("$.toGive[*].id", contains(morning, afternoon)))
                .andExpect(jsonPath("$.toGive[*].late", contains(false, false)))
                .andExpect(jsonPath("$.withDriver[*].late", contains(false)))
                .andExpect(content().json("""
                        {"toGive":[{"visitDay":"2026-12-24","halfDay":"MORNING",
                                    "sender":{"name":"Omar Client","phone":"+212600000002"},
                                    "collectionAddress":"5 rue du Client","agencyName":"Agence Guéliz",
                                    "moreThan20Kg":true,"missedVisits":0,"driver":null},{}],
                         "withDriver":[{"driver":{"name":"Vera Van"}}],"toReceive":[]}"""))
                .andExpect(content().string(not(containsString("200001"))))
                .andExpect(content().string(not(containsString("idNumber"))));

        clock.set(LocalDateTime.of(2026, 12, 24, 13, 0));
        getAs(MARRAKECH, CITY_COLLECTIONS)
                .andExpect(jsonPath("$.toGive[*].late", contains(true, false)))
                .andExpect(jsonPath("$.withDriver[*].late", contains(true)));
    }

    @Test
    void anotherCity_seesNothingAndChangesNothing() throws Exception {
        String planned = recordedCollection();
        String parcel = collectedParcel(givenCollection(MOTORBIKE));

        getAs(CASABLANCA, CITY_COLLECTIONS).andExpect(jsonPath("$.toGive", empty()))
                .andExpect(jsonPath("$.withDriver", empty())).andExpect(jsonPath("$.toReceive", empty()));
        assertRefusedIds(giveCollections(CASABLANCA, MOTORBIKE, planned), planned);
        receiveCollections(CASABLANCA, MOTORBIKE, "55", parcel).andExpect(status().isConflict());

        assertThat(collection(planned)).containsEntry("driver_id", null);
        assertPlace(parcel, "CREATED", "ON_ROAD", "MAR");
    }

    // --- give ---

    @Test
    void driver_canBeChangedUntilTheParcelIsCollected() throws Exception {
        String id = givenCollection(MOTORBIKE);
        giveCollections(MARRAKECH, VAN, id).andExpect(status().isNoContent());
        getAs(MOUNIR, DRIVER_COLLECTIONS).andExpect(jsonPath("$.planned", empty()));
        getAs(VERA, DRIVER_COLLECTIONS).andExpect(jsonPath("$.planned[*].id", contains(id)));

        giveCollections(MARRAKECH, MOTORBIKE, id).andExpect(status().isNoContent());
        collectedParcel(id);

        assertRefusedIds(giveCollections(MARRAKECH, VAN, id), id);
    }

    @Test
    void give_isAllOrNothing() throws Exception {
        String planned = recordedCollection();
        String canceled = recordedCollection();
        cancelCollection(SARA, canceled).andExpect(status().isOk());
        String unknown = UUID.randomUUID().toString();

        assertRefusedIds(giveCollections(MARRAKECH, VAN, planned, canceled, unknown), canceled, unknown);

        assertThat(collection(planned)).containsEntry("driver_id", null);
    }

    @Test
    void heavyParcel_isNotForAMotorbike() throws Exception {
        String light = recordedCollection();
        String heavy = recordedCollection(body("2026-12-24", "MORNING", true));

        assertRefusedIds(giveCollections(MARRAKECH, MOTORBIKE, light, heavy), heavy)
                .andExpect(jsonPath("$.message").value("These parcels are too heavy for a motorbike"));
        assertThat(collection(light)).containsEntry("driver_id", null);

        giveCollections(MARRAKECH, VAN, light, heavy).andExpect(status().isNoContent());
        assertThat(collection(heavy)).containsEntry("driver_id", VAN).containsEntry("driver_type", "VAN");
    }

    @Test
    void onlyAMotorbikeOrVanDriverOfTheCity_canHaveAVisit() throws Exception {
        String id = recordedCollection();

        giveCollections(MARRAKECH, TRUCK, id).andExpect(status().isBadRequest());
        giveCollections(MARRAKECH, UUID.randomUUID(), id).andExpect(status().isBadRequest());
        giveCollections(MARRAKECH, VAN).andExpect(status().isBadRequest());
        when(identityClient.getDrivers()).thenThrow(answer(503, IdentityClient.class, "identity"));
        giveCollections(MARRAKECH, VAN, id).andExpect(status().isServiceUnavailable());

        assertThat(collection(id)).containsEntry("driver_id", null);
    }

    // --- receive ---

    @Test
    void parcelsToReceive_areGroupedByDriver_withTheirCash() throws Exception {
        String first = collectedParcel(givenCollection(MOTORBIKE));
        String second = collectedParcel(givenCollection(MOTORBIKE));
        String heavier = trackingNumber(collect(VERA, givenCollection(VAN), "12", "76").andExpect(status().isOk()));

        getAs(MARRAKECH, CITY_COLLECTIONS).andExpect(status().isOk())
                .andExpect(jsonPath("$.toReceive[*].driver.name", contains("Mounir Motorbike", "Vera Van")))
                .andExpect(jsonPath("$.toReceive[0].driver.id").value(MOTORBIKE.toString()))
                .andExpect(jsonPath("$.toReceive[0].totalCash").value(110))
                .andExpect(jsonPath("$.toReceive[0].parcels[*].trackingNumber", containsInAnyOrder(first, second)))
                .andExpect(jsonPath("$.toReceive[1].totalCash").value(76))
                .andExpect(jsonPath("$.toReceive[1].parcels[*].trackingNumber", contains(heavier)))
                .andExpect(jsonPath("$.toReceive[1].parcels[0].weightKg").value(12))
                .andExpect(jsonPath("$.toReceive[1].parcels[0].cash").value(76))
                .andExpect(jsonPath("$.toReceive[1].parcels[0].visitDay").value("2026-12-24"))
                .andExpect(jsonPath("$.toReceive[1].parcels[0].halfDay").value("MORNING"))
                .andExpect(jsonPath("$.toReceive[1].parcels[0].collectedAt").value("2026-12-23T14:00:00Z"))
                .andExpect(content().string(not(containsString("Omar"))));
    }

    @Test
    void confirmedParcel_isAtTheWarehouse_andTheOthersStayWithTheDriver() throws Exception {
        String id = givenCollection(MOTORBIKE);
        String parcel = collectedParcel(id);
        String other = collectedParcel(givenCollection(MOTORBIKE));

        receiveCollections(MARRAKECH, MOTORBIKE, "55", parcel).andExpect(status().isNoContent());

        assertPlace(parcel, "AT_ORIGIN_WAREHOUSE", "WAREHOUSE", "MAR");
        assertThat(history(parcel)).containsExactlyInAnyOrder("CREATED HOME - MAR", "AT_ORIGIN_WAREHOUSE WAREHOUSE - MAR");
        assertThat(statusEvents(parcel)).isEqualTo(1);
        assertThat(cashEvents(parcel)).containsExactly("COLLECTED_AT_HOME 55.00");
        assertThat(collection(id)).containsEntry("received_by_name", "Driss Dispatcher");
        assertThat(collection(id).get("received_at")).isNotNull();
        assertPlace(other, "CREATED", "ON_ROAD", "MAR");
        getAs(MARRAKECH, CITY_COLLECTIONS)
                .andExpect(jsonPath("$.toReceive[0].parcels[*].trackingNumber", contains(other)))
                .andExpect(jsonPath("$.toReceive[0].totalCash").value(55));
        getAs(MOUNIR, DRIVER_COLLECTIONS).andExpect(jsonPath("$.cash").value(55));

        receiveCollections(MARRAKECH, MOTORBIKE, "55", parcel).andExpect(status().isConflict())
                .andExpect(jsonPath("$.trackingNumbers", contains(parcel)));
        assertThat(statusEvents(parcel)).isEqualTo(1);
    }

    @Test
    void wrongCash_changesNothing() throws Exception {
        String first = collectedParcel(givenCollection(MOTORBIKE));
        String second = collectedParcel(givenCollection(MOTORBIKE));

        for (String cash : new String[]{"55", "109.99", "111", "0"}) {
            receiveCollections(MARRAKECH, MOTORBIKE, cash, first, second).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.expectedAmount").value(110));
        }

        assertPlace(first, "CREATED", "ON_ROAD", "MAR");
        assertPlace(second, "CREATED", "ON_ROAD", "MAR");
        getAs(MARRAKECH, CITY_COLLECTIONS).andExpect(jsonPath("$.toReceive[0].totalCash").value(110));
        receiveCollections(MARRAKECH, MOTORBIKE, "110.00", first, second).andExpect(status().isNoContent());
        getAs(MARRAKECH, CITY_COLLECTIONS).andExpect(jsonPath("$.toReceive", empty()));
    }

    @Test
    void parcelOfAnotherDriver_refusesTheWholeRequest() throws Exception {
        String parcel = collectedParcel(givenCollection(MOTORBIKE));
        String ofVera = trackingNumber(collect(VERA, givenCollection(VAN), "3", "55"));

        receiveCollections(MARRAKECH, MOTORBIKE, "110", parcel, ofVera).andExpect(status().isConflict())
                .andExpect(jsonPath("$.trackingNumbers", contains(ofVera)));
        receiveCollections(MARRAKECH, MOTORBIKE, "0").andExpect(status().isBadRequest());
        receiveCollections(MARRAKECH, MOTORBIKE, "null", parcel).andExpect(status().isBadRequest());

        assertPlace(parcel, "CREATED", "ON_ROAD", "MAR");
    }

    /** The number of queries does not depend on the number of parcels. */
    @Test
    void lists_needAsManyQueriesForOneParcelAsForThree() throws Exception {
        recordedCollection();
        givenCollection(MOTORBIKE);
        collectedParcel(givenCollection(MOTORBIKE));
        long city = countQueries(MARRAKECH, CITY_COLLECTIONS);
        long driver = countQueries(MOUNIR, DRIVER_COLLECTIONS);
        long agency = countQueries(SARA, AGENT_COLLECTIONS);
        for (int i = 0; i < 2; i++) {
            recordedCollection();
            givenCollection(MOTORBIKE);
            collectedParcel(givenCollection(MOTORBIKE));
        }

        assertThat(countQueries(MARRAKECH, CITY_COLLECTIONS)).isEqualTo(city).isEqualTo(2);
        assertThat(countQueries(MOUNIR, DRIVER_COLLECTIONS)).isEqualTo(driver).isEqualTo(1);
        assertThat(countQueries(SARA, AGENT_COLLECTIONS)).isEqualTo(agency).isEqualTo(1);
    }

    private static ResultActions assertRefusedIds(ResultActions result, String... ids) throws Exception {
        return result.andExpect(status().isConflict())
                .andExpect(jsonPath("$.collectionIds", containsInAnyOrder(ids)));
    }

    private static String body(String day, String halfDay, boolean moreThan20Kg) {
        return collectionBody(UUID.randomUUID(), MAARIF, "AGENCY", null, day, halfDay, moreThan20Kg);
    }
}
