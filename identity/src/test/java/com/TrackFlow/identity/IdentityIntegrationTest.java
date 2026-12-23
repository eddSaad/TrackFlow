package com.TrackFlow.identity;

import com.TrackFlow.identity.entities.Customer;
import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.IdType;
import com.TrackFlow.identity.entities.enums.Role;
import com.TrackFlow.identity.feign.NetworkClient;
import com.TrackFlow.identity.feign.NotificationClient;
import com.TrackFlow.identity.repositories.CustomerRepository;
import com.TrackFlow.identity.repositories.UserRepository;
import com.jayway.jsonpath.JsonPath;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Shared set-up: real security, real BCrypt and real transactions on H2. Only the other services are mocked.
 * The tests are not transactional, so a commit or a rollback of the application is really seen.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(IdentityIntegrationTest.ClockConfiguration.class)
abstract class IdentityIntegrationTest {

    protected static final String PASSWORD = "password123";
    protected static final String ADMIN_EMAIL = "admin@example.com";

    @TestConfiguration
    static class ClockConfiguration {
        @Bean
        @Primary
        MutableClock mutableClock() {
            return new MutableClock();
        }
    }

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected MutableClock clock;
    @Autowired
    protected UserRepository userRepository;
    @Autowired
    protected CustomerRepository customerRepository;
    @Autowired
    protected PasswordEncoder passwordEncoder;
    @Autowired
    protected JdbcTemplate jdbcTemplate;
    @MockitoBean
    protected NotificationClient notificationClient;
    @MockitoBean
    protected NetworkClient networkClient;

    @BeforeEach
    void emptyDatabase() {
        clock.reset();
        jdbcTemplate.update("DELETE FROM password_codes");
        jdbcTemplate.update("DELETE FROM registration_sessions");
        jdbcTemplate.update("DELETE FROM customers");
        jdbcTemplate.update("DELETE FROM users");
    }

    protected User saveUser(Role role, String email, String idNumber) {
        User user = new User();
        user.setFirstName("Sara");
        user.setLastName("Test");
        user.setIdType(IdType.CIN);
        user.setIdNumber(idNumber);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(PASSWORD));
        user.setPhoneNumber("+212600000000");
        user.setRole(role);
        return userRepository.save(user);
    }

    protected Customer saveCustomer(String idNumber, String phone, String email) {
        Customer customer = new Customer();
        customer.setIdType(IdType.CIN);
        customer.setIdNumber(idNumber);
        customer.setFirstName("Omar");
        customer.setLastName("Client");
        customer.setPhone(phone);
        customer.setEmail(email);
        return customerRepository.save(customer);
    }

    protected static FeignException feignError(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "/", Map.of(), null, StandardCharsets.UTF_8, null);
        return FeignException.errorStatus("call",
                Response.builder().status(status).request(request).headers(Map.of()).build());
    }

    protected ResultActions postJson(String path, String body) throws Exception {
        return mockMvc.perform(json(post(path), body));
    }

    protected ResultActions login(String email, String password) throws Exception {
        return postJson("/v1/api/auth/login", """
                {"email":"%s","password":"%s"}""".formatted(email, password));
    }

    protected String token(String email, String password) throws Exception {
        String body = login(email, password).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    protected static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    protected static MockHttpServletRequestBuilder bearer(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }
}
