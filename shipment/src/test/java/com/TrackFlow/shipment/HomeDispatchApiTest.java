package com.TrackFlow.shipment;

import com.TrackFlow.shipment.clients.IdentityClient;
import com.TrackFlow.shipment.entities.DeliveryTry;
import com.TrackFlow.shipment.entities.Driver;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.DriverType;
import com.TrackFlow.shipment.repositories.DeliveryTryRepository;
import com.TrackFlow.shipment.security.Dispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.json.JsonCompareMode;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HomeDispatchApiTest extends HomeDeliveryIntegrationTest {

    @Autowired
    private DeliveryTryRepository deliveryTryRepository;

    @Test
    void homes_threeLists_ofTheCity() throws Exception {
        String toGive = homeParcelInTheWarehouse("09:00", "3");
        String given = homeParcelInTheWarehouse("09:10", "3");
        String out = homeParcelInTheWarehouse("09:20", "3");
        collectAt(MARRAKECH, SARA, "09:30", parcel(DAOUDIATE), homeParcel(MAARIF, "3"));
        giveHome(MARRAKECH, OTHER_MOTORBIKE, given).andExpect(status().isNoContent());
        goOut(MARRAKECH, out);

        getAs(MARRAKECH, HOMES).andExpect(status().isOk())
                .andExpect(jsonPath("$.toGive[*].trackingNumber", contains(toGive)))
                .andExpect(jsonPath("$.given[*].trackingNumber", contains(given)))
                .andExpect(jsonPath("$.out[*].trackingNumber", contains(out)))
                .andExpect(content().json("""
                        {"toGive":[{"weightKg":3,"recipient":{"name":"Hind Recipient","phone":"0611111111"},
                                    "streetAddress":"12 rue des Tests","failedTries":0,"lastFailureReason":null,
                                    "addressToCorrect":false,"driver":null}],
                         "given":[{"driver":{"id":"%s","name":"Mina Motorbike"}}],
                         "out":[{"driver":{"id":"%s","name":"Mounir Motorbike"}}]}"""
                        .formatted(OTHER_MOTORBIKE, MOTORBIKE)))
                .andExpect(jsonPath("$.toGive[0].expectedDeliveryDate").isNotEmpty());
        getAs(CASABLANCA, HOMES).andExpect(jsonPath("$.toGive", empty()))
                .andExpect(jsonPath("$.given", empty())).andExpect(jsonPath("$.out", empty()));
    }

    @Test
    void driverCanChange_untilTheParcelIsTaken() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        giveHome(MARRAKECH, MOTORBIKE, parcel).andExpect(status().isNoContent());

        giveHome(MARRAKECH, OTHER_MOTORBIKE, parcel).andExpect(status().isNoContent());

        assertThat(deliveryTryRepository.count()).isEqualTo(1);
        take(MOUNIR, parcel).andExpect(status().isConflict());
        take(MINA, parcel).andExpect(status().isNoContent());
        giveHome(MARRAKECH, MOTORBIKE, parcel).andExpect(status().isConflict())
                .andExpect(jsonPath("$.trackingNumbers", contains(parcel)));
        deliver(MOUNIR, parcel).andExpect(status().isNotFound());
        deliver(MINA, parcel).andExpect(status().isNoContent());
    }

    @Test
    void maximumWeight_dependsOnTheTypeOfDriver() throws Exception {
        String light = homeParcelInTheWarehouse("09:00", "20");
        String heavy = homeParcelInTheWarehouse("09:10", "20.01");

        giveHome(MARRAKECH, MOTORBIKE, light, heavy).andExpect(status().isConflict())
                .andExpect(jsonPath("$.trackingNumbers", contains(heavy)));
        assertThat(deliveryTryRepository.count()).isZero();

        giveHome(MARRAKECH, MOTORBIKE, light).andExpect(status().isNoContent());
        giveHome(MARRAKECH, VAN, heavy).andExpect(status().isNoContent());
    }

    /** Identity lists only the active drivers of the city of the dispatcher. */
    @Test
    void intercityDriver_orDriverNotListedByIdentity_isRefused() throws Exception {
        String parcel = homeParcelInTheWarehouse();

        giveHome(MARRAKECH, TRUCK, parcel).andExpect(status().isBadRequest());
        giveHome(MARRAKECH, UUID.randomUUID(), parcel).andExpect(status().isBadRequest());

        assertThat(deliveryTryRepository.count()).isZero();
    }

    @Test
    void give_isAllOrNothing() throws Exception {
        String good = homeParcelInTheWarehouse("09:00", "3");
        String forTheAgency = parcel(DAOUDIATE);
        collectAt(MARRAKECH, SARA, "09:10", forTheAgency);

        giveHome(MARRAKECH, MOTORBIKE, good, forTheAgency, "TF-UNKNOWN").andExpect(status().isConflict())
                .andExpect(jsonPath("$.trackingNumbers", containsInAnyOrder(forTheAgency, "TF-UNKNOWN")));
        giveHome(CASABLANCA, MOTORBIKE, good).andExpect(status().isConflict());

        assertThat(deliveryTryRepository.count()).isZero();
    }

    @Test
    void identityUnavailable_returns503_andSavesNothing() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        reset(identityClient);
        when(identityClient.getDrivers()).thenThrow(answer(503, IdentityClient.class, "identity"));

        giveHome(MARRAKECH, MOTORBIKE, parcel).andExpect(status().isServiceUnavailable());

        assertThat(deliveryTryRepository.count()).isZero();
    }

    @Test
    void theDatabaseRefusesASecondOpenTry() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        giveHome(MARRAKECH, MOTORBIKE, parcel).andExpect(status().isNoContent());
        Shipment shipment = shipmentRepository.findByTrackingNumber(parcel).orElseThrow();
        DeliveryTry second = new DeliveryTry(shipment, new Driver(OTHER_MOTORBIKE, "Mina", DriverType.MOTORBIKE),
                new Dispatcher(UUID.randomUUID(), "Driss", "MAR"), clock.instant());

        assertThatThrownBy(() -> deliveryTryRepository.saveAndFlush(second))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void address_isCorrectedOnlyWhenItIsWrong_andInTheCity() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        String body = "{\"streetAddress\":\"14 rue Neuve\"}";
        correctAddress(MARRAKECH, parcel, body).andExpect(status().isConflict());
        failedTry(MARRAKECH, parcel, "WRONG_ADDRESS", "TRY_AGAIN");

        correctAddress(CASABLANCA, parcel, body).andExpect(status().isForbidden());
        correctAddress(MARRAKECH, "TF-UNKNOWN", body).andExpect(status().isNotFound());
        for (String wrong : List.of("{}", "{\"streetAddress\":\"  \"}",
                "{\"streetAddress\":\"%s\"}".formatted("a".repeat(256)))) {
            correctAddress(MARRAKECH, parcel, wrong).andExpect(status().isBadRequest());
        }

        assertThat(shipment(parcel)).containsEntry("street_address", "12 rue des Tests")
                .containsEntry("address_to_correct", true);
    }

    @Test
    void returns_areGroupedByDriver_andTheOthersStayInTheList() throws Exception {
        String absent = homeParcelInTheWarehouse("09:00", "3");
        String refused = homeParcelInTheWarehouse("09:10", "3");
        String ofMina = homeParcelInTheWarehouse("09:20", "3");
        String stillOut = homeParcelInTheWarehouse("09:30", "3");
        goOut(MARRAKECH, absent, refused, stillOut);
        giveHome(MARRAKECH, OTHER_MOTORBIKE, ofMina).andExpect(status().isNoContent());
        take(MINA, ofMina).andExpect(status().isNoContent());
        fail(MOUNIR, absent, "ABSENT").andExpect(status().isOk());
        fail(MOUNIR, refused, "REFUSED").andExpect(status().isOk());
        fail(MINA, ofMina, "PREFERS_AGENCY").andExpect(status().isOk());

        getAs(MARRAKECH, HOMES + "/returns").andExpect(status().isOk())
                .andExpect(jsonPath("$[*].driver.name", contains("Mina Motorbike", "Mounir Motorbike")))
                .andExpect(jsonPath("$[0].parcels", hasSize(1)))
                .andExpect(jsonPath("$[1].parcels", hasSize(2)))
                .andExpect(content().json("""
                        [{"parcels":[{"trackingNumber":"%s","weightKg":3,"reason":"PREFERS_AGENCY","failedTries":0,
                                      "nextStep":{"type":"ROUND","cityCode":"MAR","agencyName":"Agence Daoudiate"}}]},
                         {"parcels":[{"trackingNumber":"%s","reason":"ABSENT","failedTries":1,
                                      "nextStep":{"type":"HOME_DELIVERY","cityCode":"MAR"}},
                                     {"trackingNumber":"%s","reason":"REFUSED","failedTries":0,
                                      "nextStep":{"type":"ROUND","agencyName":"Agence Guéliz"}}]}]"""
                        .formatted(ofMina, absent, refused), JsonCompareMode.LENIENT));
        getAs(CASABLANCA, HOMES + "/returns").andExpect(jsonPath("$", empty()));

        confirmHome(MARRAKECH, MOTORBIKE, absent, ofMina).andExpect(status().isConflict())
                .andExpect(jsonPath("$.trackingNumbers", contains(ofMina)));
        confirmHome(MARRAKECH, MOTORBIKE, stillOut).andExpect(status().isConflict());
        confirmHome(CASABLANCA, MOTORBIKE, absent).andExpect(status().isConflict());
        assertPlace(absent, "DELIVERY_FAILED", "ON_ROAD", "MAR");

        confirmHome(MARRAKECH, MOTORBIKE, absent).andExpect(status().isNoContent());
        confirmHome(MARRAKECH, MOTORBIKE, absent).andExpect(status().isConflict());
        getAs(MARRAKECH, HOMES + "/returns")
                .andExpect(jsonPath("$[1].parcels[*].trackingNumber", contains(refused)));
        assertThat(jdbcTemplate.queryForMap("SELECT * FROM delivery_try WHERE shipment_id = ?", absent))
                .containsEntry("return_confirmed_by_name", "Driss Dispatcher")
                .doesNotContainEntry("returned_at", null);
    }

    @Test
    void invalidRequests_return400() throws Exception {
        for (String url : List.of("/give", "/returns")) {
            sendAs(MARRAKECH, HOMES + url, "{}").andExpect(status().isBadRequest());
            sendAs(MARRAKECH, HOMES + url, "{\"driverId\":\"%s\",\"trackingNumbers\":[]}".formatted(VAN))
                    .andExpect(status().isBadRequest());
        }
    }
}
