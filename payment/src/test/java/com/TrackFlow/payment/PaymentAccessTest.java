package com.TrackFlow.payment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PaymentAccessTest extends PaymentIntegrationTest {

    @Test
    void agent_readsTheDay() throws Exception {
        mockMvc.perform(get(DAY).with(SARA)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"DISPATCHER", "DELIVERY_PERSON", "CUSTOMER", "ADMIN", "SERVICE"})
    void otherRoles_areRefused(String role) throws Exception {
        mockMvc.perform(get(DAY).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role))
                        .jwt(token -> token.claim("userId", SARA_ID.toString()).claim("agencyId", GUELIZ.toString()))))
                .andExpect(status().isForbidden());
    }

    @Test
    void withoutToken_isRefused() throws Exception {
        mockMvc.perform(get(DAY)).andExpect(status().isUnauthorized());
    }

    @Test
    void agentWithoutAgency_isRefused() throws Exception {
        mockMvc.perform(get(DAY).with(agent(UUID.randomUUID(), null))).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("No agency is assigned to your account"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT", "PATCH", "DELETE"})
    void movements_cannotBeChanged(String method) throws Exception {
        mockMvc.perform(request(HttpMethod.valueOf(method), DAY).with(SARA)).andExpect(status().isMethodNotAllowed());
    }
}
