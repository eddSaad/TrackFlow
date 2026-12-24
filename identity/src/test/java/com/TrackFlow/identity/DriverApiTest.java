package com.TrackFlow.identity;

import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.DriverType;
import com.TrackFlow.identity.entities.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DriverApiTest extends IdentityIntegrationTest {

    private static final String DRIVERS = "/v1/api/staff/drivers";
    private static final String DISPATCHER_EMAIL = "dispatcher@example.com";

    private User van;

    @BeforeEach
    void createStaff() {
        saveEmployee(Role.DISPATCHER, DISPATCHER_EMAIL, "MAR", null);
        van = saveEmployee(Role.DELIVERY_PERSON, "van@example.com", "MAR", DriverType.VAN);
        saveEmployee(Role.DELIVERY_PERSON, "truck@example.com", "MAR", DriverType.INTERCITY);
        saveEmployee(Role.DELIVERY_PERSON, "van.cas@example.com", "CAS", DriverType.VAN);
    }

    @Test
    void dispatcher_readsTheDriversOfHisCity() throws Exception {
        drivers("").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void type_filtersTheDrivers_andOnlyFourFieldsAreReturned() throws Exception {
        drivers("?type=VAN").andExpect(status().isOk()).andExpect(content().json("""
                [{"id":"%s","firstName":"Sara","lastName":"Test","driverType":"VAN"}]""".formatted(van.getId()),
                JsonCompareMode.STRICT));
        drivers("?type=INTERCITY").andExpect(jsonPath("$[*].driverType", contains("INTERCITY")));
        drivers("?type=MOTORBIKE").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void inactiveOrNotActivatedDrivers_areHidden() throws Exception {
        van.setEnabled(false);
        userRepository.save(van);
        User invited = saveEmployee(Role.DELIVERY_PERSON, "invited@example.com", "MAR", DriverType.VAN);
        invited.setActivated(false);
        userRepository.save(invited);

        drivers("?type=VAN").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void city_isTheOneOfTheToken() throws Exception {
        String token = token(DISPATCHER_EMAIL, PASSWORD);
        jdbcTemplate.update("UPDATE users SET city_code = 'CAS' WHERE email = ?", DISPATCHER_EMAIL);

        mockMvc.perform(bearer(get(DRIVERS + "?type=VAN"), token))
                .andExpect(jsonPath("$[*].id", contains(van.getId().toString())));
    }

    @Test
    void unknownType_returns400() throws Exception {
        drivers("?type=TRUCK").andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"ADMIN", "AGENT", "DELIVERY_PERSON", "CUSTOMER"})
    void otherRoles_areRefused(Role role) throws Exception {
        saveUser(role, "other@example.com", "OTHER");

        mockMvc.perform(bearer(get(DRIVERS), token("other@example.com", PASSWORD))).andExpect(status().isForbidden());
    }

    @Test
    void noToken_isRefused() throws Exception {
        mockMvc.perform(get(DRIVERS)).andExpect(status().isUnauthorized());
    }

    @Test
    void otherStaffUrls_stayReservedForAdmins() throws Exception {
        String token = token(DISPATCHER_EMAIL, PASSWORD);

        mockMvc.perform(bearer(get("/v1/api/staff"), token)).andExpect(status().isForbidden());
        mockMvc.perform(bearer(get("/v1/api/staff/" + van.getId()), token)).andExpect(status().isForbidden());
    }

    private ResultActions drivers(String query) throws Exception {
        return mockMvc.perform(bearer(get(DRIVERS + query), token(DISPATCHER_EMAIL, PASSWORD)));
    }

    private User saveEmployee(Role role, String email, String cityCode, DriverType driverType) {
        User user = saveUser(role, email, email);
        user.setCityCode(cityCode);
        user.setDriverType(driverType);
        return userRepository.save(user);
    }
}
