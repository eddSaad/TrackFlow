package com.TrackFlow.tracking;

import com.TrackFlow.tracking.controllers.TrackingController;
import com.TrackFlow.tracking.dtos.AgentTrackingEventResponse;
import com.TrackFlow.tracking.dtos.CustomerTrackingEventResponse;
import com.TrackFlow.tracking.entities.enums.FailureReason;
import com.TrackFlow.tracking.entities.enums.PlaceType;
import com.TrackFlow.tracking.entities.enums.ShipmentStatus;
import com.TrackFlow.tracking.exceptions.customeExcepions.TrackingNotFoundException;
import com.TrackFlow.tracking.security.CustomAccessDeniedHandler;
import com.TrackFlow.tracking.security.CustomAuthenticationEntryPoint;
import com.TrackFlow.tracking.security.SecurityConfig;
import com.TrackFlow.tracking.services.TrackingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TrackingController.class)
@Import({SecurityConfig.class, CustomAccessDeniedHandler.class, CustomAuthenticationEntryPoint.class})
class TrackingControllerTest {

    private static final String CUSTOMER_URL = "/v1/api/tracking/customer/shipment-historique/TF1";
    private static final String AGENT_URL = "/v1/api/tracking/agent/shipment-historique/TF1";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TrackingService trackingService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private final UUID customerId = UUID.randomUUID();

    @Test
    void customer_withRoleAndClaim_returns200() throws Exception {
        when(trackingService.getShipmentHistorizesByTrackingNumberForCustomer("TF1", customerId))
                .thenReturn(List.of(new CustomerTrackingEventResponse(
                        null, ShipmentStatus.RECEIVED_AT_AGENCY, PlaceType.AGENCY, "Agence Guéliz", "MAR", Instant.now(), null)));

        mockMvc.perform(get(CUSTOMER_URL)
                        .with(jwt().jwt(j -> j.claim("customerId", customerId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].newStatus").value("RECEIVED_AT_AGENCY"))
                .andExpect(jsonPath("$[0].placeType").value("AGENCY"))
                .andExpect(jsonPath("$[0].cityCode").value("MAR"))
                .andExpect(jsonPath("$[0].place").value("Agence Guéliz"))
                .andExpect(jsonPath("$[0].changedByName").doesNotExist());
    }

    @Test
    void customer_seesTheReasonOfAFailedDelivery_withoutTheDriver() throws Exception {
        when(trackingService.getShipmentHistorizesByTrackingNumberForCustomer("TF1", customerId))
                .thenReturn(List.of(new CustomerTrackingEventResponse(ShipmentStatus.OUT_FOR_DELIVERY,
                        ShipmentStatus.DELIVERY_FAILED, PlaceType.HOME, null, "CAS", Instant.now(), FailureReason.ABSENT)));

        mockMvc.perform(get(CUSTOMER_URL)
                        .with(jwt().jwt(j -> j.claim("customerId", customerId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].placeType").value("HOME"))
                .andExpect(jsonPath("$[0].failureReason").value("ABSENT"))
                .andExpect(jsonPath("$[0].changedByName").doesNotExist());
    }

    @Test
    void customer_withoutToken_returns401() throws Exception {
        mockMvc.perform(get(CUSTOMER_URL))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(trackingService);
    }

    @Test
    void customer_withAgentRole_returns403() throws Exception {
        mockMvc.perform(get(CUSTOMER_URL)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_AGENT"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(trackingService);
    }

    @Test
    void customer_missingCustomerIdClaim_returns403() throws Exception {
        mockMvc.perform(get(CUSTOMER_URL)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(trackingService);
    }

    @Test
    void customer_invalidCustomerIdClaim_returns403() throws Exception {
        mockMvc.perform(get(CUSTOMER_URL)
                        .with(jwt().jwt(j -> j.claim("customerId", "not-a-uuid"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(trackingService);
    }

    @Test
    void customer_notFound_returns404() throws Exception {
        when(trackingService.getShipmentHistorizesByTrackingNumberForCustomer(eq("TF1"), any()))
                .thenThrow(new TrackingNotFoundException("not found"));

        mockMvc.perform(get(CUSTOMER_URL)
                        .with(jwt().jwt(j -> j.claim("customerId", customerId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void agent_withRole_returns200() throws Exception {
        when(trackingService.getShipmentHistorizesByTrackingNumberForAgent("TF1"))
                .thenReturn(List.of(new AgentTrackingEventResponse(ShipmentStatus.RECEIVED_AT_AGENCY,
                        ShipmentStatus.CANCELED, PlaceType.AGENCY, "Agence Guéliz", "MAR", "Sara Agent", Instant.now(), null)));

        mockMvc.perform(get(AGENT_URL)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_AGENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].previousStatus").value("RECEIVED_AT_AGENCY"))
                .andExpect(jsonPath("$[0].newStatus").value("CANCELED"))
                .andExpect(jsonPath("$[0].place").value("Agence Guéliz"))
                .andExpect(jsonPath("$[0].placeType").value("AGENCY"))
                .andExpect(jsonPath("$[0].cityCode").value("MAR"))
                .andExpect(jsonPath("$[0].changedByName").value("Sara Agent"));
    }

    @Test
    void agent_withCustomerRole_returns403() throws Exception {
        mockMvc.perform(get(AGENT_URL)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(trackingService);
    }

    @Test
    void agent_notFound_returns404() throws Exception {
        when(trackingService.getShipmentHistorizesByTrackingNumberForAgent("TF1"))
                .thenThrow(new TrackingNotFoundException("not found"));

        mockMvc.perform(get(AGENT_URL)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_AGENT"))))
                .andExpect(status().isNotFound());
    }
}