package com.TrackFlow.shipment;

import com.TrackFlow.shipment.clients.IdentityClient;
import com.TrackFlow.shipment.clients.NetworkClient;
import com.TrackFlow.shipment.dtos.clients.AgencyResponse;
import com.TrackFlow.shipment.dtos.clients.CustomerResponse;
import com.TrackFlow.shipment.entities.OutboxEvent;
import com.TrackFlow.shipment.entities.Shipment;
import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ShipmentCreationTest extends ShipmentIntegrationTest {

    private static final String USED_NUMBER = "TF-20261223-AAAAAAAA";
    private static final String FREE_NUMBER = "TF-20261223-BBBBBBBB";

    // --- creation ---

    @Test
    void creation_returnsTheShipmentReceivedAtTheAgency() throws Exception {
        create(SARA, homeDeliveryBody(UUID.randomUUID()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trackingNumber").value(matchesPattern("TF-\\d{8}-[0-9A-F]{8}")))
                .andExpect(content().json("""
                        {"status":"RECEIVED_AT_AGENCY","customerId":"%s",
                         "senderName":"Omar Client","senderPhone":"+212600000002",
                         "recipient":{"name":"Hind Recipient","phone":"0611111111","email":"hind@example.com"},
                         "origin":{"agencyId":"%s","agencyName":"Agence Guéliz","cityCode":"MAR"},
                         "destination":{"agencyId":"%s","agencyName":"Agence Maârif","cityCode":"CAS"},
                         "deliveryMode":"HOME","streetAddress":"12 rue des Tests","weightKg":12,"distanceKm":285,
                         "price":{"base":25,"distance":10,"extraWeight":21,"homeDelivery":20,"total":76},
                         "expectedDeliveryDate":"2026-12-26","allowedActions":["CANCEL"]}"""
                        .formatted(CUSTOMER_ID, GUELIZ, MAARIF)));
    }

    @Test
    void creation_savesHistoryAndEvent() throws Exception {
        String trackingNumber = createdTrackingNumber();

        Map<String, Object> line = jdbcTemplate.queryForMap("SELECT * FROM shipment_status_history");
        assertThat(line)
                .containsEntry("shipment_id", trackingNumber)
                .containsEntry("from_status", null)
                .containsEntry("to_status", "RECEIVED_AT_AGENCY")
                .containsEntry("place_type", "AGENCY")
                .containsEntry("place", "Agence Guéliz")
                .containsEntry("city_code", "MAR")
                .containsEntry("changed_by_name", "Sara Agent")
                .containsKey("changed_by_id");

        OutboxEvent event = onlyEvent("SHIPMENT_CREATED");
        assertThat(event.getAggregateId()).isEqualTo(trackingNumber);
        assertThat(event.getPayload())
                .contains("eventId", trackingNumber, CUSTOMER_ID.toString(), "\"newStatus\":\"RECEIVED_AT_AGENCY\"",
                        "\"placeType\":\"AGENCY\"", "Agence Guéliz", "\"cityCode\":\"MAR\"", "Sara Agent", "occurredAt")
                .doesNotContain("Hind", "0611111111", "Omar", "+212600000002", "@example.com", "rue des Tests");
    }

    @Test
    void homeDelivery_isAllowedFromTheSameAgency() throws Exception {
        create(SARA, creationBody(UUID.randomUUID(), GUELIZ, "HOME", "12 rue des Tests", "5"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.price.total").value(45));
    }

    @Test
    void valuesOfTheServer_areIgnoredInTheRequest() throws Exception {
        String body = homeDeliveryBody(UUID.randomUUID()).replaceFirst("\\{", """
                {"status":"DELIVERED","price":{"total":1},"expectedDeliveryDate":"2020-01-01",
                 "origin":{"agencyId":"%s"},""".formatted(MAARIF));

        create(SARA, body).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("RECEIVED_AT_AGENCY"))
                .andExpect(jsonPath("$.price.total").value(76))
                .andExpect(jsonPath("$.expectedDeliveryDate").value("2026-12-26"))
                .andExpect(jsonPath("$.origin.agencyId").value(GUELIZ.toString()));
    }

    // --- cash ---

    @Test
    void creation_savesTheCashEvent() throws Exception {
        String trackingNumber = createdTrackingNumber();

        OutboxEvent event = onlyEvent("SHIPMENT_CASH");
        assertThat(event.getAggregateId()).isEqualTo(trackingNumber);
        assertThat(event.getPayload())
                .contains("eventId", "\"trackingNumber\":\"" + trackingNumber + "\"", "\"type\":\"SHIPMENT_PAID\"",
                        "\"amount\":76.00", "\"agencyId\":\"" + GUELIZ + "\"", "\"agentId\":", "\"agentName\":\"Sara Agent\"",
                        "\"occurredAt\":\"2026-12-23T14:00:00Z\"")
                .doesNotContain("Hind", "0611111111", "Omar", "+212600000002", "@example.com", "rue des Tests");
    }

    @ParameterizedTest
    @ValueSource(strings = {"75.99", "76.01", "0", "55"})
    void wrongAmount_isRefusedWithTheRightOne(String cashReceived) throws Exception {
        assertRefused(409, create(SARA, homeBodyWithCash(cashReceived))
                .andExpect(jsonPath("$.expectedAmount").value(76))
                .andExpect(jsonPath("$.message").value("The right amount is 76.00 MAD")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "-76", "76.001", "\"cash\""})
    void missingOrInvalidAmount_isRefused(String cashReceived) throws Exception {
        assertRefused(400, create(SARA, homeBodyWithCash(cashReceived)));
    }

    @Test
    void absentAmount_isRefused() throws Exception {
        assertRefused(400, create(SARA, homeBodyWithCash("76").replaceFirst(",\\s*\"cashReceived\":76", "")));
    }

    @Test
    void sameAmountWithOtherDecimals_isAccepted() throws Exception {
        create(SARA, homeBodyWithCash("76.0")).andExpect(status().isCreated());
    }

    @Test
    void failureAfterTheCashEvent_savesNothing() throws Exception {
        doAnswer(call -> {
            call.callRealMethod();
            throw new IllegalStateException("failure at the end of the transaction");
        }).when(shipmentOutbox).addCash(any(), any(), any(), any());

        create(SARA, homeDeliveryBody(UUID.randomUUID())).andExpect(status().isInternalServerError());

        assertThat(shipmentRepository.count()).isZero();
        assertThat(outboxEventRepository.count()).isZero();
    }

    // --- refusals: identity is never called, so no customer is created ---

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "100.01", "5.123", "null"})
    void invalidWeight_isRefused(String weightKg) throws Exception {
        assertRefused(400, create(SARA,
                creationBody(UUID.randomUUID(), MAARIF, "HOME", "12 rue des Tests", weightKg)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "5.25", "100"})
    void weightInTheLimits_isAccepted(String weightKg) throws Exception {
        create(SARA, creationBody(UUID.randomUUID(), MAARIF, "HOME", "12 rue des Tests", weightKg))
                .andExpect(status().isCreated());
    }

    @ParameterizedTest
    @ValueSource(strings = {"06 11 11 11 11", "0611", "phone"})
    void invalidRecipientPhone_isRefused(String phone) throws Exception {
        assertRefused(400, create(SARA, homeDeliveryBody(UUID.randomUUID()).replace("0611111111", phone)));
    }

    @Test
    void homeDeliveryWithoutStreetAddress_isRefused() throws Exception {
        assertRefused(400, create(SARA, creationBody(UUID.randomUUID(), MAARIF, "HOME", null, "12")));
        assertRefused(400, create(SARA, creationBody(UUID.randomUUID(), MAARIF, "HOME", "  ", "12")));
    }

    @Test
    void agencyDeliveryWithStreetAddress_isRefused() throws Exception {
        assertRefused(400, create(SARA,
                creationBody(UUID.randomUUID(), MAARIF, "AGENCY", "12 rue des Tests", "12")));
    }

    @Test
    void agencyDeliveryToTheSameAgency_isRefused() throws Exception {
        assertRefused(400, create(SARA, creationBody(UUID.randomUUID(), GUELIZ, "AGENCY", null, "12")));
    }

    @Test
    void inactiveDestination_isRefused() throws Exception {
        assertRefused(400, create(SARA, creationBody(UUID.randomUUID(), CLOSED_AGENCY, "AGENCY", null, "12")));
    }

    @Test
    void unknownDestination_isRefused() throws Exception {
        UUID unknown = UUID.randomUUID();
        when(networkClient.getAgency(unknown)).thenThrow(networkAnswer(404));

        assertRefused(400, create(SARA, creationBody(UUID.randomUUID(), unknown, "AGENCY", null, "12")));
    }

    @Test
    void inactiveOrigin_isRefused() throws Exception {
        assertRefused(409, create(agent("Agent Closed", CLOSED_AGENCY), homeDeliveryBody(UUID.randomUUID())));
    }

    @Test
    void agentWithoutAgency_isRefused() throws Exception {
        assertRefused(403, create(agent("No Agency", null), homeDeliveryBody(UUID.randomUUID()))
                .andExpect(jsonPath("$.message").value("No agency is assigned to your account")));
    }

    @Test
    void idOfAnotherName_returns409() throws Exception {
        when(identityClient.findOrCreateCustomer(any())).thenThrow(identityAnswer(409));

        create(SARA, homeDeliveryBody(UUID.randomUUID())).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This ID belongs to another name"));

        assertThat(shipmentRepository.count()).isZero();
    }

    // --- same requestId ---

    @Test
    void sameRequestAgain_returnsTheFirstShipment() throws Exception {
        String body = homeDeliveryBody(UUID.randomUUID());
        String first = trackingNumber(create(SARA, body).andExpect(status().isCreated()));

        create(SARA, body).andExpect(status().isOk()).andExpect(jsonPath("$.trackingNumber").value(first));

        assertOneShipment();
        verify(identityClient, times(1)).findOrCreateCustomer(any());
    }

    @Test
    void sameRequestIdFromAnotherAgent_returns409() throws Exception {
        String body = homeDeliveryBody(UUID.randomUUID());
        create(SARA, body).andExpect(status().isCreated());

        create(agent("Colleague", GUELIZ), body).andExpect(status().isConflict());

        assertOneShipment();
    }

    @Test
    void simultaneousIdenticalRequests_createOneShipment() throws Exception {
        // Both requests wait here, after the search of a first shipment and before the save
        CyclicBarrier bothChecked = new CyclicBarrier(2);
        when(identityClient.findOrCreateCustomer(any())).thenAnswer(call -> {
            bothChecked.await(10, TimeUnit.SECONDS);
            return new CustomerResponse(CUSTOMER_ID, "Omar", "Client", "+212600000002", "client@example.com");
        });
        String body = homeDeliveryBody(UUID.randomUUID());
        Callable<ResultActions> request = () -> create(SARA, body);

        List<ResultActions> results;
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(request);
            var second = executor.submit(request);
            results = List.of(first.get(), second.get());
        }

        assertThat(results).extracting(result -> result.andReturn().getResponse().getStatus())
                .containsExactlyInAnyOrder(201, 200);
        assertThat(trackingNumber(results.get(0))).isEqualTo(trackingNumber(results.get(1)));
        assertOneShipment();
    }

    // --- tracking number already used ---

    @Test
    void trackingNumberAlreadyUsed_isReplacedByANewOne() throws Exception {
        doReturn(USED_NUMBER, USED_NUMBER, FREE_NUMBER).when(trackingNumberGenerator).generate();
        create(SARA, homeDeliveryBody(UUID.randomUUID())).andExpect(status().isCreated());
        Map<String, Object> firstShipment = shipmentRow(USED_NUMBER);

        create(SARA, creationBody(UUID.randomUUID(), MAARIF, "AGENCY", null, "3"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trackingNumber").value(FREE_NUMBER))
                .andExpect(jsonPath("$.deliveryMode").value("AGENCY"));

        assertThat(shipmentRow(USED_NUMBER)).isEqualTo(firstShipment);
        assertThat(shipmentRepository.count()).isEqualTo(2);
        assertThat(jdbcTemplate.queryForList("SELECT shipment_id FROM shipment_status_history", String.class))
                .containsExactlyInAnyOrder(USED_NUMBER, FREE_NUMBER);
        assertThat(outboxEventRepository.findAll()).extracting(OutboxEvent::getAggregateId)
                .containsExactlyInAnyOrder(USED_NUMBER, USED_NUMBER, FREE_NUMBER, FREE_NUMBER);
    }

    @Test
    void trackingNumberAlwaysUsed_isRefusedAfterThreeTries() throws Exception {
        doReturn(USED_NUMBER).when(trackingNumberGenerator).generate();
        create(SARA, homeDeliveryBody(UUID.randomUUID())).andExpect(status().isCreated());
        Map<String, Object> firstShipment = shipmentRow(USED_NUMBER);
        clearInvocations(trackingNumberGenerator);

        create(SARA, homeDeliveryBody(UUID.randomUUID())).andExpect(status().isConflict());

        verify(trackingNumberGenerator, times(3)).generate();
        assertThat(shipmentRow(USED_NUMBER)).isEqualTo(firstShipment);
        assertOneShipment();
    }

    // --- other services down ---

    @Test
    void networkAnswering503Twice_isCalledAgain() throws Exception {
        when(networkClient.getAgency(GUELIZ))
                .thenThrow(networkAnswer(503), networkAnswer(503))
                .thenReturn(new AgencyResponse(GUELIZ, "Agence Guéliz", "MAR", "1 rue du Test", "+212500000001", true));

        create(SARA, homeDeliveryBody(UUID.randomUUID())).andExpect(status().isCreated());
    }

    @Test
    void identityAnswering503_isCalledThreeTimes() throws Exception {
        when(identityClient.findOrCreateCustomer(any())).thenThrow(identityAnswer(503));

        create(SARA, homeDeliveryBody(UUID.randomUUID())).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("Identity service unavailable"));

        verify(identityClient, times(3)).findOrCreateCustomer(any());
        assertThat(shipmentRepository.count()).isZero();
    }

    @Test
    void networkWithoutAnswer_returns503_andIdentityIsNotCalled() throws Exception {
        when(networkClient.getDistance("MAR", "CAS")).thenThrow(noAnswer(NetworkClient.class, "network"));

        assertRefused(503, create(SARA, homeDeliveryBody(UUID.randomUUID()))
                .andExpect(jsonPath("$.message").value("Network service unavailable")));
    }

    @Test
    void unexpectedAnswerOfAService_returns502() throws Exception {
        when(networkClient.getAgency(GUELIZ)).thenThrow(networkAnswer(500));

        assertRefused(502, create(SARA, homeDeliveryBody(UUID.randomUUID()))
                .andExpect(jsonPath("$.message").value("Network service call failed")));
    }

    // --- steps ---

    private static String homeBodyWithCash(String cashReceived) {
        return creationBody(UUID.randomUUID(), MAARIF, "HOME", "12 rue des Tests", "12", cashReceived);
    }

    private void assertRefused(int status, ResultActions result) throws Exception {
        result.andExpect(status().is(status));
        verifyNoInteractions(identityClient);
        assertThat(shipmentRepository.count()).isZero();
        assertThat(outboxEventRepository.count()).isZero();
    }

    private Map<String, Object> shipmentRow(String trackingNumber) {
        return jdbcTemplate.queryForMap("SELECT * FROM shipment WHERE tracking_number = ?", trackingNumber);
    }

    private void assertOneShipment() {
        List<Shipment> shipments = shipmentRepository.findAll();
        assertThat(shipments).hasSize(1);
        String trackingNumber = shipments.getFirst().getTrackingNumber();
        assertThat(onlyEvent("SHIPMENT_CREATED").getAggregateId()).isEqualTo(trackingNumber);
        assertThat(onlyEvent("SHIPMENT_CASH").getAggregateId()).isEqualTo(trackingNumber);
    }

    private OutboxEvent onlyEvent(String type) {
        List<OutboxEvent> events = outboxEventRepository.findAll().stream()
                .filter(event -> event.getEventType().equals(type))
                .toList();
        assertThat(events).hasSize(1);
        return events.getFirst();
    }

    private static FeignException networkAnswer(int status) {
        return answer(status, NetworkClient.class, "network");
    }

    private static FeignException identityAnswer(int status) {
        return answer(status, IdentityClient.class, "identity");
    }
}
