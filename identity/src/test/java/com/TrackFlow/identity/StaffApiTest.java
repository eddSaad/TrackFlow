package com.TrackFlow.identity;

import com.TrackFlow.identity.dtos.clients.network.AgencyResponse;
import com.TrackFlow.identity.dtos.clients.network.CityResponse;
import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.Role;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StaffApiTest extends IdentityIntegrationTest {

    private static final String STAFF = "/v1/api/staff";
    private static final UUID GUELIZ = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID CLOSED = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID UNKNOWN = UUID.fromString("00000000-0000-0000-0000-000000000003");

    private static final String AGENT = "\"role\":\"AGENT\",\"agencyId\":\"" + GUELIZ + "\"";
    private static final String DISPATCHER = "\"role\":\"DISPATCHER\",\"cityCode\":\"CAS\"";
    private static final String DRIVER = "\"role\":\"DELIVERY_PERSON\",\"cityCode\":\"CAS\",\"driverType\":\"VAN\"";

    private User admin;
    private String adminToken;

    @BeforeEach
    void createAdminAndNetwork() throws Exception {
        admin = saveUser(Role.ADMIN, ADMIN_EMAIL, "ADMIN-0001");
        adminToken = token(ADMIN_EMAIL, PASSWORD);
        when(networkClient.getAgency(GUELIZ)).thenReturn(new AgencyResponse(GUELIZ, "MAR", true));
        when(networkClient.getAgency(CLOSED)).thenReturn(new AgencyResponse(CLOSED, "MAR", false));
        when(networkClient.getAgency(UNKNOWN)).thenThrow(feignError(404));
        when(networkClient.getCity("CAS")).thenReturn(new CityResponse("CAS"));
        when(networkClient.getCity("XXX")).thenThrow(feignError(404));
    }

    // --- creation ---

    @Test
    void agent_getsTheCityOfHisAgency() throws Exception {
        create("AG1", AGENT).andExpect(status().isCreated())
                .andExpect(jsonPath("$.agencyId").value(GUELIZ.toString()))
                .andExpect(jsonPath("$.cityCode").value("MAR"))
                .andExpect(jsonPath("$.email").value("ag1@example.com"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.activated").value(false))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void dispatcherAndDriver_areCreatedInTheirCity() throws Exception {
        create("DI1", DISPATCHER).andExpect(status().isCreated()).andExpect(jsonPath("$.cityCode").value("CAS"));
        create("DR1", DRIVER).andExpect(status().isCreated()).andExpect(jsonPath("$.driverType").value("VAN"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "\"role\":\"AGENT\"",
            "\"role\":\"AGENT\",\"cityCode\":\"CAS\"",
            "\"role\":\"AGENT\",\"agencyId\":\"00000000-0000-0000-0000-000000000001\",\"driverType\":\"VAN\"",
            "\"role\":\"AGENT\",\"agencyId\":\"00000000-0000-0000-0000-000000000002\"",
            "\"role\":\"AGENT\",\"agencyId\":\"00000000-0000-0000-0000-000000000003\"",
            "\"role\":\"DISPATCHER\"",
            "\"role\":\"DISPATCHER\",\"cityCode\":\"XXX\"",
            "\"role\":\"DISPATCHER\",\"cityCode\":\"CAS\",\"driverType\":\"VAN\"",
            "\"role\":\"DISPATCHER\",\"cityCode\":\"CAS\",\"agencyId\":\"00000000-0000-0000-0000-000000000001\"",
            "\"role\":\"DELIVERY_PERSON\",\"cityCode\":\"CAS\"",
            "\"role\":\"DELIVERY_PERSON\",\"driverType\":\"VAN\"",
            "\"role\":\"DELIVERY_PERSON\",\"cityCode\":\"CAS\",\"driverType\":\"TRUCK\"",
            "\"role\":\"ADMIN\"",
            "\"role\":\"CUSTOMER\""
    })
    void wrongRoleData_returns400_andSavesNothing(String roleData) throws Exception {
        create("AG1", roleData).andExpect(status().isBadRequest());

        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void newEmployee_isInvited_andCannotLogInYet() throws Exception {
        create("AG1", AGENT).andExpect(status().isCreated());

        verify(notificationClient, timeout(5000))
                .sendInvitation(argThat(mail -> mail.recipient().equals("ag1@example.com")));
        login("ag1@example.com", PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void invitationNotSent_keepsTheAccount_andCanBeSentAgain() throws Exception {
        when(notificationClient.sendInvitation(any())).thenThrow(feignError(503));
        String id = createdId("AG1", AGENT);
        verify(notificationClient, timeout(5000)).sendInvitation(any());

        asAdmin(post(STAFF + "/" + id + "/invitation")).andExpect(status().isServiceUnavailable());
        assertThat(userRepository.existsByEmail("ag1@example.com")).isTrue();

        reset(notificationClient);
        asAdmin(post(STAFF + "/" + id + "/invitation")).andExpect(status().isNoContent());
        verify(notificationClient).sendInvitation(any());
    }

    @Test
    void invitation_isRefused_forAnActivatedAccount() throws Exception {
        User agent = saveUser(Role.AGENT, "agent@example.com", "AG9");

        asAdmin(post(STAFF + "/" + agent.getId() + "/invitation")).andExpect(status().isConflict());

        verify(notificationClient, never()).sendInvitation(any());
    }

    @Test
    void duplicateEmailOrId_returns409() throws Exception {
        create("AG1", AGENT).andExpect(status().isCreated());

        asAdmin(json(post(STAFF), body("AG2", "AG1@Example.com", AGENT))).andExpect(status().isConflict());
        asAdmin(json(post(STAFF), body("AG1", "other@example.com", AGENT))).andExpect(status().isConflict());
    }

    @Test
    void networkDown_returns503_andSavesNothing() throws Exception {
        when(networkClient.getAgency(GUELIZ)).thenThrow(feignError(503));

        create("AG1", AGENT).andExpect(status().isServiceUnavailable());

        assertThat(userRepository.count()).isEqualTo(1);
        verify(notificationClient, never()).sendInvitation(any());
    }

    // --- security ---

    @Test
    void agentIsRefused_andNoTokenToo() throws Exception {
        saveUser(Role.AGENT, "agent@example.com", "AG9");
        String agentToken = token("agent@example.com", PASSWORD);

        mockMvc.perform(bearer(get(STAFF), agentToken)).andExpect(status().isForbidden());
        mockMvc.perform(bearer(json(post(STAFF), body("AG1", "ag1@example.com", AGENT)), agentToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(STAFF)).andExpect(status().isUnauthorized());
    }

    // --- reading ---

    @Test
    void list_isFilteredAndPaged() throws Exception {
        createdId("AG1", AGENT);
        createdId("DI1", DISPATCHER);
        String driver = createdId("DR1", DRIVER);
        saveUser(Role.CUSTOMER, "client@example.com", "CL1");
        setActive(driver, false).andExpect(status().isOk());

        list("").andExpect(jsonPath("$.totalElements").value(4)).andExpect(jsonPath("$.size").value(20));
        list("?role=AGENT").andExpect(jsonPath("$.content[*].idNumber", contains("AG1")));
        list("?agencyId=" + GUELIZ).andExpect(jsonPath("$.content[*].idNumber", contains("AG1")));
        list("?cityCode=CAS").andExpect(jsonPath("$.totalElements").value(2));
        list("?cityCode=CAS&active=true").andExpect(jsonPath("$.content[*].idNumber", contains("DI1")));
        list("?size=3&page=1").andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @ParameterizedTest
    @ValueSource(strings = {"?size=101", "?size=0", "?page=-1", "?role=BOSS", "?agencyId=abc", "/abc"})
    void invalidParameter_returns400(String query) throws Exception {
        asAdmin(get(STAFF + query)).andExpect(status().isBadRequest());
    }

    @Test
    void unknownStaffMember_returns404_andACustomerIsNotOne() throws Exception {
        User customer = saveUser(Role.CUSTOMER, "client@example.com", "CL1");

        asAdmin(get(STAFF + "/" + admin.getId())).andExpect(status().isOk());
        asAdmin(get(STAFF + "/" + UNKNOWN)).andExpect(status().isNotFound());
        asAdmin(get(STAFF + "/" + customer.getId())).andExpect(status().isNotFound());
    }

    // --- changes ---

    @Test
    void update_changesOnlyTheAllowedFields() throws Exception {
        String id = createdId("DR1", DRIVER);

        asAdmin(json(put(STAFF + "/" + id), """
                {"firstName":"New","lastName":"Name","phone":"0600000009","cityCode":"CAS","driverType":"MOTORBIKE",
                 "role":"ADMIN","email":"hacker@example.com","idNumber":"HACK"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("New"))
                .andExpect(jsonPath("$.phone").value("0600000009"))
                .andExpect(jsonPath("$.driverType").value("MOTORBIKE"))
                .andExpect(jsonPath("$.role").value("DELIVERY_PERSON"))
                .andExpect(jsonPath("$.email").value("dr1@example.com"))
                .andExpect(jsonPath("$.idNumber").value("DR1"));
    }

    @Test
    void update_whenNetworkIsDown_returns503_andSavesNothing() throws Exception {
        String id = createdId("DR1", DRIVER);
        when(networkClient.getCity("CAS")).thenThrow(feignError(503));

        asAdmin(json(put(STAFF + "/" + id), """
                {"firstName":"New","lastName":"Name","phone":"0600000009","cityCode":"CAS","driverType":"VAN"}"""))
                .andExpect(status().isServiceUnavailable());

        asAdmin(get(STAFF + "/" + id)).andExpect(jsonPath("$.firstName").value("Sara"));
    }

    @Test
    void admin_cannotDeactivateHimself() throws Exception {
        setActive(admin.getId().toString(), false).andExpect(status().isConflict());

        asAdmin(get(STAFF)).andExpect(status().isOk());
    }

    // --- steps ---

    private ResultActions create(String idNumber, String roleData) throws Exception {
        return asAdmin(json(post(STAFF), body(idNumber, idNumber + "@Example.com", roleData)));
    }

    private String createdId(String idNumber, String roleData) throws Exception {
        String body = create(idNumber, roleData).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions setActive(String id, boolean active) throws Exception {
        return asAdmin(json(patch(STAFF + "/" + id + "/active"), "{\"active\":" + active + "}"));
    }

    private ResultActions list(String query) throws Exception {
        return asAdmin(get(STAFF + query)).andExpect(status().isOk());
    }

    private ResultActions asAdmin(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(bearer(request, adminToken));
    }

    private static String body(String idNumber, String email, String roleData) {
        return """
                {"firstName":"Sara","lastName":"Staff","idType":"CIN","idNumber":"%s","email":"%s",
                 "phone":"+212600000001",%s}""".formatted(idNumber, email, roleData);
    }
}
