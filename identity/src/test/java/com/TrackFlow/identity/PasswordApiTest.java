package com.TrackFlow.identity;

import com.TrackFlow.identity.dtos.clients.noification.SendPasswordCodeRequest;
import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PasswordApiTest extends IdentityIntegrationTest {

    private static final String EMAIL = "agent@example.com";
    private static final String NEW_PASSWORD = "new-password-1";
    private static final Duration ONE_MINUTE = Duration.ofSeconds(61);

    @Autowired
    private ThreadPoolTaskExecutor executor;

    private User agent;

    @BeforeEach
    void createAgent() {
        agent = saveUser(Role.AGENT, EMAIL, "AG100001");
    }

    @AfterEach
    void waitForTheBackground() {
        await().atMost(Duration.ofSeconds(20)).until(() -> executor.getActiveCount() == 0
                && executor.getThreadPoolExecutor().getQueue().isEmpty());
    }

    // --- code ---

    @Test
    void newPassword_activatesTheAccount_andReplacesTheOldOne() throws Exception {
        agent.setActivated(false);
        userRepository.save(agent);

        askCode(EMAIL);
        reset(lastCode(), NEW_PASSWORD).andExpect(status().isNoContent());

        login(EMAIL, PASSWORD).andExpect(status().isUnauthorized());
        login(EMAIL, NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void knownUnknownAndDisabledEmails_getTheSameAnswer() throws Exception {
        saveUser(Role.AGENT, "disabled@example.com", "AG100002");
        User disabled = userRepository.findByEmail("disabled@example.com").orElseThrow();
        disabled.setEnabled(false);
        userRepository.save(disabled);

        MvcResult known = askCode(EMAIL);
        MvcResult unknown = askCode("ghost@example.com");
        MvcResult disabledAnswer = askCode("disabled@example.com");

        assertThat(sentCodes()).isEqualTo(1);
        for (MvcResult other : new MvcResult[]{unknown, disabledAnswer}) {
            assertThat(other.getResponse().getContentAsString()).isEqualTo(known.getResponse().getContentAsString());
            assertThat(other.getResponse().getHeaderNames()).isEqualTo(known.getResponse().getHeaderNames());
        }
    }

    @Test
    void answer_doesNotWaitForTheEmail() throws Exception {
        CountDownLatch emailMayLeave = new CountDownLatch(1);
        when(notificationClient.sendPasswordCode(any())).thenAnswer(call -> {
            emailMayLeave.await(20, TimeUnit.SECONDS);
            return null;
        });

        // This would last 20 seconds if the email left during the request
        long start = System.nanoTime();
        postJson("/v1/api/auth/password/code", emailBody(EMAIL)).andExpect(status().isNoContent());
        Duration duration = Duration.ofNanos(System.nanoTime() - start);
        emailMayLeave.countDown();

        assertThat(duration).isLessThan(Duration.ofSeconds(10));
    }

    @Test
    void codes_areStoredHashed() throws Exception {
        askCode(EMAIL);

        String stored = jdbcTemplate.queryForObject("SELECT code_hash FROM password_codes", String.class);
        assertThat(stored).startsWith("$2").doesNotContain(lastCode());
    }

    // --- limits ---

    @Test
    void secondCode_before60Seconds_isNotSent() throws Exception {
        askCode(EMAIL);
        askCode(EMAIL);
        assertThat(sentCodes()).isEqualTo(1);

        clock.advance(ONE_MINUTE);
        askCode(EMAIL);
        assertThat(sentCodes()).isEqualTo(2);
    }

    @Test
    void sixthCodeInAnHour_isNotSent() throws Exception {
        for (int i = 0; i < 6; i++) {
            askCode(EMAIL);
            clock.advance(ONE_MINUTE);
        }
        assertThat(sentCodes()).isEqualTo(5);

        clock.advance(Duration.ofHours(1));
        askCode(EMAIL);
        assertThat(sentCodes()).isEqualTo(6);
    }

    // --- wrong codes ---

    @Test
    void fiveWrongCodes_endTheRightOne() throws Exception {
        askCode(EMAIL);
        String code = lastCode();
        for (int i = 0; i < 5; i++) {
            refused(reset(code.equals("000000") ? "000001" : "000000", NEW_PASSWORD));
        }

        refused(reset(code, NEW_PASSWORD));

        // Really committed, although each request ended with an exception
        assertThat(jdbcTemplate.queryForObject("SELECT wrong_tries FROM password_codes", Integer.class)).isEqualTo(5);
    }

    @Test
    void code_isUsableOnlyOnce() throws Exception {
        askCode(EMAIL);
        reset(lastCode(), NEW_PASSWORD).andExpect(status().isNoContent());

        refused(reset(lastCode(), "other-password"));
    }

    @Test
    void expiredCode_unknownAccount_andReplacedCode_getTheSameAnswer() throws Exception {
        askCode(EMAIL);
        String first = lastCode();
        clock.advance(ONE_MINUTE);
        askCode(EMAIL);
        String second = lastCode();
        if (!first.equals(second)) {
            refused(reset(first, NEW_PASSWORD));
        }

        clock.advance(Duration.ofMinutes(5).plusSeconds(1));
        refused(reset(second, NEW_PASSWORD));
        refused(postJson("/v1/api/auth/password/reset", """
                {"email":"ghost@example.com","code":"123456","newPassword":"%s"}""".formatted(NEW_PASSWORD)));
    }

    @Test
    void refusal_hasTheSameMinimumDuration_forKnownAndUnknownAccounts() throws Exception {
        askCode(EMAIL);
        String wrong = lastCode().equals("000000") ? "000001" : "000000";

        for (String email : new String[]{EMAIL, "ghost@example.com"}) {
            long start = System.nanoTime();
            refused(postJson("/v1/api/auth/password/reset", """
                    {"email":"%s","code":"%s","newPassword":"%s"}""".formatted(email, wrong, NEW_PASSWORD)));
            assertThat(Duration.ofNanos(System.nanoTime() - start)).isGreaterThanOrEqualTo(Duration.ofMillis(500));
        }
    }

    @Test
    void accountDisabledAfterTheCode_isRefused() throws Exception {
        askCode(EMAIL);
        agent.setEnabled(false);
        userRepository.save(agent);

        refused(reset(lastCode(), NEW_PASSWORD));
    }

    @ParameterizedTest
    @ValueSource(ints = {7, 73})
    void passwordTooShortOrTooLong_returns400(int length) throws Exception {
        askCode(EMAIL);

        reset(lastCode(), "p".repeat(length)).andExpect(status().isBadRequest());
        reset(lastCode(), "p".repeat(72)).andExpect(status().isNoContent());
    }

    @Test
    void passwordOver72Bytes_returns400() throws Exception {
        askCode(EMAIL);

        reset(lastCode(), "é".repeat(40)).andExpect(status().isBadRequest());
    }

    // --- steps ---

    /** Also waits for the background work, so that the next step sees its result. */
    private MvcResult askCode(String email) throws Exception {
        MvcResult result = postJson("/v1/api/auth/password/code", emailBody(email))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""))
                .andReturn();
        waitForTheBackground();
        return result;
    }

    private ResultActions reset(String code, String newPassword) throws Exception {
        return postJson("/v1/api/auth/password/reset", """
                {"email":"%s","code":"%s","newPassword":"%s"}""".formatted(EMAIL, code, newPassword));
    }

    private void refused(ResultActions reset) throws Exception {
        reset.andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Invalid or expired code"));
    }

    private String lastCode() {
        ArgumentCaptor<SendPasswordCodeRequest> request = ArgumentCaptor.forClass(SendPasswordCodeRequest.class);
        verify(notificationClient, atLeastOnce()).sendPasswordCode(request.capture());
        return request.getValue().code();
    }

    private int sentCodes() {
        return mockingDetails(notificationClient).getInvocations().size();
    }

    private static String emailBody(String email) {
        return """
                {"email":"%s"}""".formatted(email);
    }
}
