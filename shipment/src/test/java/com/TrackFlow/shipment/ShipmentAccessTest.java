package com.TrackFlow.shipment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ShipmentAccessTest extends ShipmentIntegrationTest {

    private static final String CLIENT_API = "/v1/api/shipment/client/";

    @ParameterizedTest
    @ValueSource(strings = {"CUSTOMER", "DELIVERY_PERSON", "DISPATCHER"})
    void agentUrls_areRefusedToOtherRoles(String role) throws Exception {
        for (MockHttpServletRequestBuilder request : agentRequests(createdTrackingNumber())) {
            mockMvc.perform(request.with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role))))
                    .andExpect(status().isForbidden());
        }
        assertThat(shipmentRepository.count()).isEqualTo(1);
    }

    @Test
    void agentUrls_areRefusedWithoutToken() throws Exception {
        for (MockHttpServletRequestBuilder request : agentRequests(createdTrackingNumber())) {
            mockMvc.perform(request).andExpect(status().isUnauthorized());
        }
        assertThat(shipmentRepository.count()).isEqualTo(1);
    }

    @Test
    void everyAgent_readsEveryShipment() throws Exception {
        String trackingNumber = createdTrackingNumber();

        readAs(AGENT_OF_MAARIF, trackingNumber).andExpect(status().isOk())
                .andExpect(jsonPath("$.price.total").value(76));
        readAs(agent("No Agency", null), trackingNumber).andExpect(status().isOk());
        readAs(SARA, "TF-UNKNOWN").andExpect(status().isNotFound());
    }

    @Test
    void customer_readsHisShipment_withoutInternalData() throws Exception {
        String trackingNumber = createdTrackingNumber();

        mockMvc.perform(get(CLIENT_API + trackingNumber).with(customer(CUSTOMER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingNumber").value(trackingNumber))
                .andExpect(jsonPath("$.origin.agencyName").value("Agence Guéliz"))
                .andExpect(jsonPath("$.price.total").value(76))
                .andExpect(content().string(not(containsString("agencyId"))))
                .andExpect(content().string(not(containsString(GUELIZ.toString()))))
                .andExpect(content().string(not(containsString("Sara"))))
                .andExpect(content().string(not(containsString("createdById"))))
                .andExpect(content().string(not(containsString("allowedActions"))));
    }

    @Test
    void customer_cannotReadTheShipmentOfAnotherCustomer() throws Exception {
        mockMvc.perform(get(CLIENT_API + createdTrackingNumber()).with(customer(UUID.randomUUID())))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateStatus_doesNotExistAnymore() throws Exception {
        mockMvc.perform(patch(AGENT_API + "/updateStatus").with(SARA)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isMethodNotAllowed());
    }

    private static List<MockHttpServletRequestBuilder> agentRequests(String trackingNumber) {
        return List.of(
                post(AGENT_API + "/quote").contentType(MediaType.APPLICATION_JSON).content("{}"),
                post(AGENT_API).contentType(MediaType.APPLICATION_JSON).content(homeDeliveryBody(UUID.randomUUID())),
                get(AGENT_API + "/" + trackingNumber),
                post(AGENT_API + "/" + trackingNumber + "/cancel"));
    }
}
