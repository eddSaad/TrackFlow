package com.TrackFlow.identity;

import com.TrackFlow.identity.dtos.request.LoginRequest;
import com.TrackFlow.identity.dtos.request.RegisterRequest;
import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.IdType;
import com.TrackFlow.identity.entities.enums.Role;
import com.TrackFlow.identity.repositories.CustomerRepository;
import com.TrackFlow.identity.repositories.UserRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full stack: real security filter chain, real BCrypt, real JWT, in-memory H2.
 * Config comes from src/test/resources/application-test.yml.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    private static final String REGISTER = "/v1/api/auth/register";
    private static final String ADMIN_EMAIL = "admin@example.com";
    private static final String LOGIN = "/v1/api/auth/login";
    private static final String PROTECTED = "/v1/api/some-protected-resource";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private CustomerRepository customerRepository;

    @Autowired private PasswordEncoder passwordEncoder;

    private String adminToken;

    @BeforeEach
    void resetDbWithOneAdmin() throws Exception {
        customerRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
        userRepository.save(admin());
        adminToken = loginAndGetToken(ADMIN_EMAIL, "password123");
    }

    private User admin() {
        User admin = new User();
        admin.setFirstName("Platform");
        admin.setLastName("Admin");
        admin.setIdType(IdType.CIN);
        admin.setIdNumber("ADMIN-0001");
        admin.setEmail(ADMIN_EMAIL);
        admin.setPassword(passwordEncoder.encode("password123"));
        admin.setPhoneNumber("+212600000000");
        admin.setRole(Role.ADMIN);
        return admin;
    }

    private RegisterRequest registerRequest(String email, String idNumber) {
        return new RegisterRequest("Saad", "Ait", IdType.CIN, idNumber, email, "password123",
                "+212600000000", LocalDate.of(2000, 1, 1), "Marrakech");
    }

    private void register(RegisterRequest request) throws Exception {
        mockMvc.perform(post(REGISTER)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post(LOGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }

    // ---------------------------------------------------------------- register

    @Test
    @DisplayName("register persists an AGENT with a BCrypt-hashed password")
    void register_persistsUser() throws Exception {
        mockMvc.perform(post(REGISTER)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest("saad@example.com", "AB123456"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.email").value("saad@example.com"))
                .andExpect(jsonPath("$.role").value("AGENT"))
                .andExpect(jsonPath("$.password").doesNotExist());

        User saved = userRepository.findByEmail("saad@example.com").orElseThrow();
        assertThat(saved.getRole()).isEqualTo(Role.AGENT);
        assertThat(saved.getPassword()).isNotEqualTo("password123").startsWith("$2");
        assertThat(saved.isEnabled()).isTrue();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("register with duplicate email -> 409")
    void register_duplicateEmail() throws Exception {
        register(registerRequest("saad@example.com", "AB123456"));

        mockMvc.perform(post(REGISTER)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest("saad@example.com", "ZZ999999"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email already exists"));

        assertThat(userRepository.count()).isEqualTo(2); // admin + first agent
    }

    @Test
    @DisplayName("register with duplicate CIN -> 409")
    void register_duplicateCin() throws Exception {
        register(registerRequest("saad@example.com", "AB123456"));

        mockMvc.perform(post(REGISTER)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest("other@example.com", "AB123456"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("CIN already exists"));

        assertThat(userRepository.count()).isEqualTo(2); // admin + first agent
    }

    @Test
    @DisplayName("register with invalid body -> 400 and nothing persisted")
    void register_invalid() throws Exception {
        RegisterRequest invalid = new RegisterRequest("Saad", "Ait", IdType.CIN, "AB123456", "bad-email",
                "short", null, null, null);

        mockMvc.perform(post(REGISTER)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());

        assertThat(userRepository.count()).isEqualTo(1); // the admin only
    }

    @Test
    @DisplayName("register without a token -> 401")
    void register_withoutToken() throws Exception {
        mockMvc.perform(post(REGISTER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest("saad@example.com", "AB123456"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("register with an AGENT token -> 403")
    void register_asAgent() throws Exception {
        register(registerRequest("saad@example.com", "AB123456"));
        String agentToken = loginAndGetToken("saad@example.com", "password123");

        mockMvc.perform(post(REGISTER)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest("other@example.com", "ZZ999999"))))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------- login

    @Test
    @DisplayName("register -> login returns a bearer JWT")
    void login_success() throws Exception {
        register(registerRequest("saad@example.com", "AB123456"));

        mockMvc.perform(post(LOGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("saad@example.com", "password123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").isNumber())
                .andExpect(jsonPath("$.expirationInstant").isNotEmpty());
    }

    @Test
    @DisplayName("login with wrong password -> 401")
    void login_wrongPassword() throws Exception {
        register(registerRequest("saad@example.com", "AB123456"));

        mockMvc.perform(post(LOGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("saad@example.com", "wrong-password"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("login with unknown email -> 401 (no user enumeration)")
    void login_unknownEmail() throws Exception {
        mockMvc.perform(post(LOGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("ghost@example.com", "password123"))))
                .andExpect(status().isUnauthorized());
    }

    // --------------------------------------------------------- JWT filter chain

    @Test
    @DisplayName("protected endpoint without token -> 401")
    void protected_noToken() throws Exception {
        mockMvc.perform(get(PROTECTED)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("protected endpoint with a valid token passes the security layer")
    void protected_validToken() throws Exception {
        register(registerRequest("saad@example.com", "AB123456"));
        String token = loginAndGetToken("saad@example.com", "password123");

        MvcResult result = mockMvc.perform(get(PROTECTED)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andReturn();

        // No controller exists for this path, so we only assert we were NOT rejected by security.
        assertThat(result.getResponse().getStatus()).isNotIn(401, 403);
    }

    @Test
    @DisplayName("protected endpoint with a garbage token -> 401")
    void protected_garbageToken() throws Exception {
        mockMvc.perform(get(PROTECTED)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer not.a.jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("token of a deleted user -> 401")
    void protected_tokenOfDeletedUser() throws Exception {
        register(registerRequest("saad@example.com", "AB123456"));
        String token = loginAndGetToken("saad@example.com", "password123");
        customerRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();

        mockMvc.perform(get(PROTECTED)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }
}