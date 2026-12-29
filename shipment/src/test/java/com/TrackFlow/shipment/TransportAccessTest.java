package com.TrackFlow.shipment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TransportAccessTest extends HomeDeliveryIntegrationTest {

    @ParameterizedTest
    @ValueSource(strings = {"AGENT", "DELIVERY_PERSON", "CUSTOMER", "ADMIN"})
    void dispatchUrls_areRefusedToOtherRoles(String role) throws Exception {
        assertForbidden(role, dispatchRequests());
    }

    @ParameterizedTest
    @ValueSource(strings = {"DISPATCHER", "DELIVERY_PERSON", "CUSTOMER", "ADMIN"})
    void agencyUrls_areRefusedToOtherRoles(String role) throws Exception {
        assertForbidden(role, agencyRequests());
    }

    @ParameterizedTest
    @ValueSource(strings = {"AGENT", "DISPATCHER", "CUSTOMER", "ADMIN"})
    void driverUrls_areRefusedToOtherRoles(String role) throws Exception {
        assertForbidden(role, driverRequests());
    }

    @Test
    void newUrls_areRefusedWithoutToken() throws Exception {
        for (MockHttpServletRequestBuilder request : Stream.of(dispatchRequests(), agencyRequests(), driverRequests())
                .flatMap(List::stream).toList()) {
            mockMvc.perform(request).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void agentWithoutAgency_isRefusedAtTheDesk() throws Exception {
        getAs(agent("No Agency", null), DESK_API).andExpect(status().isForbidden());
    }

    @Test
    void dispatcherWithoutCity_isRefused() throws Exception {
        JwtRequestPostProcessor noCity = jwt().authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"))
                .jwt(token -> token.claim("userId", UUID.randomUUID().toString()).claim("name", "No City"));

        getAs(noCity, DISPATCH_API + "/rounds").andExpect(status().isForbidden());
    }

    @Test
    void lists_containNoPersonalDataOfTheCustomers() throws Exception {
        String parcel = parcel(MAARIF);
        collectAt(MARRAKECH, SARA, "12:00", parcel);

        for (String url : List.of("/rounds", "/trips", "/arrivals")) {
            getAs(MARRAKECH, DISPATCH_API + url).andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("Hind"))))
                    .andExpect(content().string(not(containsString("Omar"))))
                    .andExpect(content().string(not(containsString("0611111111"))));
        }
    }

    @Test
    void trip_containsNoPersonalDataOfTheCustomers() throws Exception {
        String parcel = parcel(MAARIF);
        collectAt(MARRAKECH, SARA, "12:00", parcel);

        startTrip(MARRAKECH, "CAS", TRUCK, parcel).andExpect(status().isCreated())
                .andExpect(content().string(not(containsString("person"))))
                .andExpect(content().string(not(containsString("Omar"))))
                .andExpect(content().string(not(containsString("Hind"))));
    }

    private void assertForbidden(String role, List<MockHttpServletRequestBuilder> requests) throws Exception {
        for (MockHttpServletRequestBuilder request : requests) {
            mockMvc.perform(request.with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role))))
                    .andExpect(status().isForbidden());
        }
    }

    private static List<MockHttpServletRequestBuilder> dispatchRequests() {
        return List.of(get(DISPATCH_API + "/rounds"), get(DISPATCH_API + "/trips"), get(DISPATCH_API + "/arrivals"),
                json(DISPATCH_API + "/rounds", "{\"time\":\"12:00\",\"driverId\":\"" + VAN + "\"}"),
                json(DISPATCH_API + "/trips", "{\"destinationCityCode\":\"CAS\",\"driverId\":\"" + TRUCK
                        + "\",\"trackingNumbers\":[\"TF-1\"]}"),
                json(DISPATCH_API + "/arrivals/" + UUID.randomUUID(), "{\"trackingNumbers\":[]}"),
                get(HOMES), get(HOMES + "/returns"),
                json(HOMES + "/give", "{\"driverId\":\"" + VAN + "\",\"trackingNumbers\":[\"TF-1\"]}"),
                json(HOMES + "/returns", "{\"driverId\":\"" + VAN + "\",\"trackingNumbers\":[\"TF-1\"]}"),
                put(HOMES + "/TF-1/address").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"streetAddress\":\"14 rue Neuve\"}"),
                get(DISPATCH_API + "/collections"),
                json(DISPATCH_API + "/collections/give", "{\"driverId\":\"" + VAN + "\",\"collectionIds\":[\""
                        + UUID.randomUUID() + "\"]}"),
                json(DISPATCH_API + "/collections/receive", "{\"driverId\":\"" + VAN
                        + "\",\"trackingNumbers\":[\"TF-1\"],\"cashReceived\":55}"));
    }

    private static List<MockHttpServletRequestBuilder> agencyRequests() {
        return List.of(get(DESK_API), get(AGENT_API + "/TF-1/calls"),
                json(DESK_API + "/give", "{\"roundId\":\"" + UUID.randomUUID() + "\",\"trackingNumbers\":[\"TF-1\"]}"),
                json(DESK_API + "/receive", "{\"trackingNumbers\":[\"TF-1\"]}"),
                json(AGENT_API + "/TF-1/calls", "{\"result\":\"ANSWERED\"}"),
                post(AGENT_API + "/TF-1/hand-over"),
                post(AGENT_API + "/TF-1/send-back"),
                post(AGENT_API + "/TF-1/give-back"),
                get(AGENT_API + "/collections"),
                json(AGENT_API + "/collections", CollectionIntegrationTest.collectionBody(UUID.randomUUID())),
                put(AGENT_API + "/collections/" + UUID.randomUUID() + "/visit").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"visitDay\":\"2026-12-24\",\"halfDay\":\"MORNING\"}"),
                post(AGENT_API + "/collections/" + UUID.randomUUID() + "/cancel"));
    }

    private static List<MockHttpServletRequestBuilder> driverRequests() {
        return List.of(get(DELIVERIES), get(DRIVER_API + "/transport"),
                json(DELIVERIES + "/take", "{\"trackingNumbers\":[\"TF-1\"]}"),
                json(DELIVERIES + "/TF-1/delivered", "{\"receivedBy\":\"RECIPIENT\"}"),
                json(DELIVERIES + "/TF-1/failed", "{\"reason\":\"ABSENT\"}"),
                get(DRIVER_API + "/collections"),
                json(DRIVER_API + "/collections/" + UUID.randomUUID() + "/quote", "{\"weightKg\":3}"),
                json(DRIVER_API + "/collections/" + UUID.randomUUID() + "/collect",
                        "{\"idChecked\":true,\"weightKg\":3,\"cashReceived\":55}"),
                json(DRIVER_API + "/collections/" + UUID.randomUUID() + "/failed", "{\"reason\":\"NO_ANSWER\"}"));
    }

    private static MockHttpServletRequestBuilder json(String url, String body) {
        return post(url).contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
