package com.TrackFlow.shipment;

import com.TrackFlow.shipment.clients.NetworkClient;
import com.TrackFlow.shipment.dtos.clients.AgencyResponse;
import com.TrackFlow.shipment.dtos.clients.CityResponse;
import com.TrackFlow.shipment.dtos.clients.CustomerResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** What the notification service receives to write an email. */
class ShipmentEmailDataTest extends HomeDeliveryIntegrationTest {

    private static final JwtRequestPostProcessor SERVICE = withRole("SERVICE");

    @BeforeEach
    void prepareNetwork() {
        when(networkClient.getCity("MAR")).thenReturn(new CityResponse("Marrakech", "مراكش"));
        when(networkClient.getCity("CAS")).thenReturn(new CityResponse("Casablanca", "الدار البيضاء"));
    }

    // --- access ---

    @ParameterizedTest
    @ValueSource(strings = {"CUSTOMER", "AGENT", "DISPATCHER", "DELIVERY_PERSON", "ADMIN"})
    void users_areRefused(String role) throws Exception {
        String parcel = parcel(MAARIF);

        emailData(withRole(role), parcel).andExpect(status().isForbidden())
                .andExpect(content().string(not(containsString("Omar"))));
    }

    @Test
    void ownerOfTheShipment_isRefused() throws Exception {
        emailData(customer(CUSTOMER_ID), parcel(MAARIF)).andExpect(status().isForbidden());
    }

    @Test
    void withoutToken_isRefused() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get(url(parcel(MAARIF)))).andExpect(status().isUnauthorized());
    }

    @Test
    void service_doesNotReadTheOtherUrls() throws Exception {
        readAs(SERVICE, parcel(MAARIF)).andExpect(status().isForbidden());
    }

    // --- sender email ---

    @Test
    void emailOfTheSender_isTheOneOfIdentity() throws Exception {
        String parcel = parcel(MAARIF);

        assertThat(shipment(parcel)).containsEntry("sender_email", "client@example.com");
        emailData(SERVICE, parcel).andExpect(jsonPath("$.sender.email").value("client@example.com"));
    }

    @Test
    void senderWithoutEmail_isAccepted() throws Exception {
        when(identityClient.findOrCreateCustomer(any()))
                .thenReturn(new CustomerResponse(CUSTOMER_ID, "Omar", "Client", "+212600000002", null));
        String parcel = parcel(MAARIF);

        assertThat(shipment(parcel)).containsEntry("sender_email", null);
        emailData(SERVICE, parcel).andExpect(status().isOk())
                .andExpect(jsonPath("$.sender.email").value(nullValue()))
                .andExpect(jsonPath("$.recipient.email").value("hind@example.com"));
    }

    // --- data of each status ---

    @Test
    void newShipment_hasExactlyTheseData_withTheNamesOfItsCreation() throws Exception {
        String parcel = parcel(MAARIF);
        when(networkClient.getAgency(MAARIF)).thenReturn(
                new AgencyResponse(MAARIF, "New name", "CAS", "2 rue du Test", "+212500000002", true));

        emailData(SERVICE, parcel).andExpect(status().isOk()).andExpect(content().json("""
                {"trackingNumber":"%s","status":"RECEIVED_AT_AGENCY","statusChangedAt":"2026-12-23T14:00:00Z",
                 "deliveryMode":"AGENCY","expectedDeliveryDate":"2026-12-25","lastDayToCollect":null,
                 "atOriginAgency":true,"givenBack":false,
                 "sender":{"name":"Omar Client","email":"client@example.com"},
                 "recipient":{"name":"Hind Recipient","email":"hind@example.com"},
                 "origin":{"agencyName":"Agence Guéliz","cityNameFr":"Marrakech","cityNameAr":"مراكش",
                           "address":"1 rue du Test","phone":"+212500000001"},
                 "destination":{"agencyName":"Agence Maârif","cityNameFr":"Casablanca","cityNameAr":"الدار البيضاء",
                                "address":"2 rue du Test","phone":"+212500000002"},
                 "settlement":null,"returnReason":null}""".formatted(parcel),
                JsonCompareMode.STRICT));
    }

    @Test
    void untilTheRecipient() throws Exception {
        String parcel = parcel(MAARIF);
        collectAt(MARRAKECH, SARA, "12:00", parcel);
        assertStatus(parcel, "AT_ORIGIN_WAREHOUSE");
        clock.set(LocalDateTime.of(2026, 12, 23, 20, 0));
        String trip = startedTrip(MARRAKECH, "CAS", parcel);
        assertStatus(parcel, "IN_TRANSIT")
                .andExpect(jsonPath("$.statusChangedAt").value("2026-12-23T20:00:00Z"))
                .andExpect(jsonPath("$.expectedDeliveryDate").value("2026-12-25"));
        confirm(CASABLANCA, trip, parcel).andExpect(status().isNoContent());
        assertStatus(parcel, "AT_DESTINATION_WAREHOUSE");

        bringTo(CASABLANCA, AGENT_OF_MAARIF, "12:00", parcel);
        assertStatus(parcel, "READY_TO_COLLECT").andExpect(jsonPath("$.lastDayToCollect").value("2027-01-07"));

        act(AGENT_OF_MAARIF, parcel, "hand-over").andExpect(status().isOk());
        assertStatus(parcel, "DELIVERED").andExpect(jsonPath("$.settlement").value(nullValue()))
                .andExpect(jsonPath("$.returnReason").value(nullValue()));
    }

    @Test
    void notCollected() throws Exception {
        String parcel = parcel(MAARIF);
        moveToMaarif(parcel);
        clock.set(LocalDateTime.of(2027, 1, 8, 9, 0));

        act(AGENT_OF_MAARIF, parcel, "send-back").andExpect(status().isOk());

        assertGoesBack(parcel, "RETURNING", "NOT_COLLECTED", 35);
    }

    @Test
    void refused_untilTheParcelIsGivenBack() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        goOut(MARRAKECH, parcel);
        assertStatus(parcel, "OUT_FOR_DELIVERY").andExpect(jsonPath("$.deliveryMode").value("HOME"));
        fail(MOUNIR, parcel, "REFUSED").andExpect(status().isOk());
        assertStatus(parcel, "DELIVERY_FAILED").andExpect(jsonPath("$.returnReason").value(nullValue()));
        confirmHome(MARRAKECH, MOTORBIKE, parcel).andExpect(status().isNoContent());
        assertGoesBack(parcel, "RETURNING", "REFUSED", 25).andExpect(jsonPath("$.atOriginAgency").value(false));

        bringTo(MARRAKECH, SARA, "17:00", parcel);
        assertGoesBack(parcel, "RETURNED", "REFUSED", 25).andExpect(jsonPath("$.atOriginAgency").value(true))
                .andExpect(jsonPath("$.givenBack").value(false));

        giveBack(SARA, parcel, "25").andExpect(status().isOk());
        assertStatus(parcel, "RETURNED").andExpect(jsonPath("$.givenBack").value(true));
    }

    /** The recipient preferred the agency, then did not come: the last failure is not the reason of the return. */
    @Test
    void notCollected_afterFailedHomeDeliveries() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        failedTry(MARRAKECH, parcel, "PREFERS_AGENCY", "AGENCY");
        bringTo(MARRAKECH, AGENT_OF_DAOUDIATE, "17:00", parcel);
        clock.set(LocalDateTime.of(2027, 1, 8, 9, 0));

        act(AGENT_OF_DAOUDIATE, parcel, "send-back").andExpect(status().isOk());

        assertGoesBack(parcel, "RETURNING", "NOT_COLLECTED", 25);
    }

    @Test
    void canceled_atTheAgency_andAtTheWarehouse() throws Exception {
        String atAgency = parcel(MAARIF);
        cancel(SARA, atAgency, "35").andExpect(status().isOk());
        assertCanceled(atAgency, 35, true);

        String atWarehouse = parcel(MAARIF);
        collectAt(MARRAKECH, SARA, "12:00", atWarehouse);
        cancel(SARA, atWarehouse, "15").andExpect(status().isOk());
        assertCanceled(atWarehouse, 15, false);
    }

    // --- errors ---

    @Test
    void unknownShipment_returns404() throws Exception {
        emailData(SERVICE, "TF-20261223-00000000").andExpect(status().isNotFound());
    }

    @Test
    void networkDown_returns503() throws Exception {
        String parcel = parcel(MAARIF);
        when(networkClient.getCity("MAR")).thenThrow(noAnswer(NetworkClient.class, "network"));

        emailData(SERVICE, parcel).andExpect(status().isServiceUnavailable());
    }

    // --- steps ---

    private ResultActions emailData(JwtRequestPostProcessor user, String parcel) throws Exception {
        return getAs(user, url(parcel));
    }

    private ResultActions assertStatus(String parcel, String expected) throws Exception {
        return emailData(SERVICE, parcel).andExpect(status().isOk()).andExpect(jsonPath("$.status").value(expected));
    }

    private ResultActions assertGoesBack(String parcel, String expected, String reason, int fee) throws Exception {
        return assertStatus(parcel, expected)
                .andExpect(jsonPath("$.returnReason").value(reason))
                .andExpect(jsonPath("$.settlement.type").value("RETURN_FEE"))
                .andExpect(jsonPath("$.settlement.amount").value(fee));
    }

    private void assertCanceled(String parcel, int refund, boolean atOriginAgency) throws Exception {
        assertStatus(parcel, "CANCELED")
                .andExpect(jsonPath("$.atOriginAgency").value(atOriginAgency))
                .andExpect(jsonPath("$.returnReason").value(nullValue()))
                .andExpect(jsonPath("$.settlement.type").value("REFUND"))
                .andExpect(jsonPath("$.settlement.amount").value(refund));
    }

    private static String url(String parcel) {
        return "/v1/api/shipment/internal/" + parcel + "/email";
    }

    private static JwtRequestPostProcessor withRole(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
