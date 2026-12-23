package com.TrackFlow.identity;

import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIntegrationTest extends IdentityIntegrationTest {

    private static final String EMAIL = "agent@example.com";
    private static final String PROTECTED = "/v1/api/some-protected-resource";

    private User agent;

    @BeforeEach
    void createAgent() {
        agent = saveUser(Role.AGENT, EMAIL, "AG100001");
    }

    // --- login ---

    @Test
    void login_returnsABearerToken() throws Exception {
        login(EMAIL, PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").isNumber())
                .andExpect(jsonPath("$.expirationInstant").isNotEmpty());
    }

    @Test
    @DisplayName("wrong password, unknown, disabled and not activated accounts all get the same 401")
    void login_isRefused_withTheSameAnswer() throws Exception {
        refused(login(EMAIL, "wrong-password"));
        refused(login("ghost@example.com", PASSWORD));

        agent.setActivated(false);
        userRepository.save(agent);
        refused(login(EMAIL, PASSWORD));

        agent.setActivated(true);
        agent.setEnabled(false);
        userRepository.save(agent);
        refused(login(EMAIL, PASSWORD));
    }

    private void refused(ResultActions login) throws Exception {
        login.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value("Invalid credentials"));
    }

    @Test
    void register_noLongerExists() throws Exception {
        postJson("/v1/api/auth/register", "{}").andExpect(status().isNotFound());
    }

    // --- JWT filter ---

    @Test
    void validToken_passesTheSecurityLayer() throws Exception {
        // No controller exists for this path: 404 means that the request was not refused
        callProtected(token(EMAIL, PASSWORD)).andExpect(status().isNotFound());
    }

    @Test
    void missingOrInvalidToken_returns401() throws Exception {
        mockMvc.perform(get(PROTECTED)).andExpect(status().isUnauthorized());
        callProtected("not.a.jwt").andExpect(status().isUnauthorized());
    }

    @Test
    void tokenOfADisabledUser_returns401() throws Exception {
        String token = token(EMAIL, PASSWORD);
        agent.setEnabled(false);
        userRepository.save(agent);

        callProtected(token).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenOfADeletedUser_returns401() throws Exception {
        String token = token(EMAIL, PASSWORD);
        userRepository.delete(agent);
        assertThat(userRepository.count()).isZero();

        callProtected(token).andExpect(status().isUnauthorized());
    }

    private ResultActions callProtected(String token) throws Exception {
        return mockMvc.perform(bearer(get(PROTECTED), token));
    }
}
