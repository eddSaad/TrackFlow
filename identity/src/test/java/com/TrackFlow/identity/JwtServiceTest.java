package com.TrackFlow.identity;

import com.TrackFlow.identity.entities.Customer;
import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.DriverType;
import com.TrackFlow.identity.entities.enums.Role;
import com.TrackFlow.identity.services.JwtService;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(Base64.getEncoder().encodeToString(new byte[32]), 3_600_000);

    @Test
    void agent_hasHisAgencyAndCity() {
        UUID agencyId = UUID.randomUUID();
        User user = user(Role.AGENT);
        user.setAgencyId(agencyId);
        user.setCityCode("MAR");

        assertThat(claims(user))
                .containsEntry("roles", List.of("AGENT"))
                .containsEntry("userId", user.getId().toString())
                .containsEntry("name", "Sara Test")
                .containsEntry("agencyId", agencyId.toString())
                .containsEntry("cityCode", "MAR")
                .doesNotContainKeys("driverType", "customerId");
    }

    @Test
    void driver_hasHisCityAndType() {
        User user = user(Role.DELIVERY_PERSON);
        user.setCityCode("CAS");
        user.setDriverType(DriverType.VAN);

        assertThat(claims(user))
                .containsEntry("cityCode", "CAS")
                .containsEntry("driverType", "VAN")
                .doesNotContainKeys("agencyId", "customerId");
    }

    @Test
    void customer_hasHisCustomerId() {
        Customer customer = new Customer();
        customer.setId(UUID.randomUUID());
        User user = user(Role.CUSTOMER);
        user.setCustomer(customer);

        assertThat(claims(user))
                .containsEntry("customerId", customer.getId().toString())
                .doesNotContainKeys("agencyId", "cityCode", "driverType");
    }

    private User user(Role role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setFirstName("Sara");
        user.setLastName("Test");
        user.setEmail("sara@example.com");
        user.setRole(role);
        return user;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> claims(User user) {
        String payload = jwtService.generateToken(user).split("\\.")[1];
        return JsonMapper.shared().readValue(Base64.getUrlDecoder().decode(payload), Map.class);
    }
}
