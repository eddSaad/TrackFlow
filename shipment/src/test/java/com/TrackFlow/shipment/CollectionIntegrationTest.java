package com.TrackFlow.shipment;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Shared steps of the tests of the collections at home. A parcel of 3 kg from Marrakech to the agency of Maârif
 * costs 55 MAD: 25 for the base, 10 for the distance and 20 for the collection.
 */
abstract class CollectionIntegrationTest extends HomeDeliveryIntegrationTest {

    protected static final String AGENT_COLLECTIONS = AGENT_API + "/collections";
    protected static final String CITY_COLLECTIONS = DISPATCH_API + "/collections";
    protected static final String DRIVER_COLLECTIONS = DRIVER_API + "/collections";

    // --- requests ---

    protected static String collectionBody(UUID requestId) {
        return collectionBody(requestId, MAARIF, "AGENCY", null, "2026-12-24", "MORNING", false);
    }

    protected static String collectionBody(UUID requestId, UUID destinationAgencyId, String deliveryMode,
                                           String streetAddress, String visitDay, String halfDay, boolean moreThan20Kg) {
        return """
                {"requestId":"%s",
                 "sender":{"idType":"CIN","idNumber":" cl200001 ","firstName":"Omar","lastName":"Client",
                           "phone":"+212600000002","email":"client@example.com"},
                 "collectionAddress":"5 rue du Client",
                 "recipient":{"name":"Hind Recipient","phone":"0611111111","email":"hind@example.com"},
                 "destinationAgencyId":"%s","deliveryMode":"%s","streetAddress":%s,
                 "visitDay":"%s","halfDay":"%s","moreThan20Kg":%s}"""
                .formatted(requestId, destinationAgencyId, deliveryMode,
                        streetAddress == null ? null : '"' + streetAddress + '"', visitDay, halfDay, moreThan20Kg);
    }

    protected ResultActions recordCollection(JwtRequestPostProcessor agent, String body) throws Exception {
        return sendAs(agent, AGENT_COLLECTIONS, body);
    }

    protected ResultActions cancelCollection(JwtRequestPostProcessor agent, String id) throws Exception {
        return sendAs(agent, AGENT_COLLECTIONS + "/" + id + "/cancel", "");
    }

    protected ResultActions planVisit(JwtRequestPostProcessor agent, String id, String day, String halfDay)
            throws Exception {
        return mockMvc.perform(put(AGENT_COLLECTIONS + "/" + id + "/visit").with(agent)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"visitDay\":\"%s\",\"halfDay\":\"%s\"}".formatted(day, halfDay)));
    }

    protected ResultActions giveCollections(JwtRequestPostProcessor dispatcher, UUID driverId, String... ids)
            throws Exception {
        return sendAs(dispatcher, CITY_COLLECTIONS + "/give",
                "{\"driverId\":\"%s\",\"collectionIds\":%s}".formatted(driverId, array(ids)));
    }

    protected ResultActions receiveCollections(JwtRequestPostProcessor dispatcher, UUID driverId, String cash,
                                               String... parcels) throws Exception {
        return sendAs(dispatcher, CITY_COLLECTIONS + "/receive",
                "{\"driverId\":\"%s\",\"trackingNumbers\":%s,\"cashReceived\":%s}"
                        .formatted(driverId, array(parcels), cash));
    }

    protected ResultActions quoteCollection(JwtRequestPostProcessor driver, String id, String weightKg)
            throws Exception {
        return sendAs(driver, DRIVER_COLLECTIONS + "/" + id + "/quote", "{\"weightKg\":" + weightKg + "}");
    }

    protected ResultActions collect(JwtRequestPostProcessor driver, String id, String weightKg, String cash)
            throws Exception {
        return sendAs(driver, DRIVER_COLLECTIONS + "/" + id + "/collect",
                "{\"idChecked\":true,\"weightKg\":%s,\"cashReceived\":%s}".formatted(weightKg, cash));
    }

    protected ResultActions failVisit(JwtRequestPostProcessor driver, String id, String reason) throws Exception {
        return sendAs(driver, DRIVER_COLLECTIONS + "/" + id + "/failed", "{\"reason\":\"" + reason + "\"}");
    }

    // --- steps that must succeed ---

    protected String recordedCollection(String body) throws Exception {
        return id(recordCollection(SARA, body).andExpect(status().isCreated()));
    }

    protected String recordedCollection() throws Exception {
        return recordedCollection(collectionBody(UUID.randomUUID()));
    }

    protected String givenCollection(UUID driverId) throws Exception {
        String id = recordedCollection();
        giveCollections(MARRAKECH, driverId, id).andExpect(status().isNoContent());
        return id;
    }

    /** Collected by the motorbike driver, for 55 MAD. */
    protected String collectedParcel(String id) throws Exception {
        return trackingNumber(collect(MOUNIR, id, "3", "55").andExpect(status().isOk()));
    }

    // --- checks ---

    protected Map<String, Object> collection(String id) {
        return jdbcTemplate.queryForMap("SELECT * FROM collection_request WHERE id = ?", UUID.fromString(id));
    }

    protected void assertCollection(String id, String state, String closingReason) {
        assertThat(collection(id)).containsEntry("state", state).containsEntry("closing_reason", closingReason);
    }

    private static String id(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }
}
