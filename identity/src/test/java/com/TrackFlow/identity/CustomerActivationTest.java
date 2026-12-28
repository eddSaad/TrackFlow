package com.TrackFlow.identity;

import com.TrackFlow.identity.dtos.clients.noification.SendOtpRequest;
import com.TrackFlow.identity.entities.Customer;
import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.Role;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CustomerActivationTest extends IdentityIntegrationTest {

    private static final String REGISTRATION = "/v1/api/auth/registration";
    private static final String ID_NUMBER = "CL200001";
    private static final String EMAIL = "client@example.com";
    private static final String PHONE = "+212600000002";
    private static final Duration ONE_MINUTE = Duration.ofSeconds(61);

    private Customer customer;

    @BeforeEach
    void createCustomer() {
        customer = saveCustomer(ID_NUMBER, PHONE, EMAIL);
    }

    // --- wrong values: the counters must survive the exception that answers 400, then the session is gone ---

    @Test
    void fiveWrongCodes_endTheSession() throws Exception {
        String session = sessionWithCode();
        String code = lastCode();

        for (int i = 0; i < 5; i++) {
            verifyCode(session, wrong(code)).andExpect(status().isBadRequest());
        }

        assertGone(verifyCode(session, code));
    }

    @Test
    void fourWrongCodes_leaveTheSessionOpen() throws Exception {
        String session = sessionWithCode();
        String code = lastCode();

        for (int i = 0; i < 4; i++) {
            verifyCode(session, wrong(code)).andExpect(status().isBadRequest());
        }

        verifyCode(session, code).andExpect(status().isNoContent());
    }

    @Test
    void fiveWrongContacts_endTheSession() throws Exception {
        String session = startSession();

        for (int i = 0; i < 5; i++) {
            verifyContact(session, "EMAIL", "other@example.com").andExpect(status().isBadRequest());
        }

        assertGone(verifyContact(session, "EMAIL", EMAIL));
    }

    @Test
    void endedSession_returns410_onEachStep() throws Exception {
        String session = verifiedSession();
        clock.advance(Duration.ofMinutes(16));

        assertGone(verifyContact(session, "EMAIL", EMAIL));
        assertGone(verifyCode(session, "000000"));
        assertGone(resend(session));
        assertGone(complete(session));
    }

    private static void assertGone(ResultActions response) throws Exception {
        response.andExpect(status().isGone())
                .andExpect(jsonPath("$.message").value("Registration session is invalid or expired"));
    }

    // --- limits ---

    @Test
    void newCode_before60Seconds_returns429() throws Exception {
        String session = sessionWithCode();

        resend(session).andExpect(status().isTooManyRequests());

        clock.advance(ONE_MINUTE);
        resend(session).andExpect(status().isNoContent());
    }

    @Test
    void fourthCodeOfASession_returns429() throws Exception {
        String session = sessionWithCode();
        for (int i = 0; i < 2; i++) {
            clock.advance(ONE_MINUTE);
            resend(session).andExpect(status().isNoContent());
        }

        clock.advance(ONE_MINUTE);
        resend(session).andExpect(status().isTooManyRequests());
    }

    @Test
    void sixthSessionInAnHour_returns429() throws Exception {
        for (int i = 0; i < 5; i++) {
            startSession();
        }
        start().andExpect(status().isTooManyRequests());

        clock.advance(Duration.ofMinutes(61));
        start().andExpect(status().isOk());
    }

    // --- ID number ---

    @Test
    void idNumber_isFoundWithoutCapitalsAndWithSpaces() throws Exception {
        postJson(REGISTRATION + "/start", """
                {"idType":"CIN","idNumber":" cl200001 "}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerFound").value(true));
    }

    // --- email only ---

    @Test
    void contactOptions_offerEmailOnly() throws Exception {
        start().andExpect(status().isOk())
                .andExpect(jsonPath("$.contactOptions[*].channel", contains("EMAIL")));
    }

    @Test
    void phoneContact_isRefused() throws Exception {
        verifyContact(startSession(), "PHONE", PHONE).andExpect(status().isBadRequest());
    }

    @Test
    void customerWithoutEmail_getsNoSession() throws Exception {
        customer.setEmail(null);
        customerRepository.save(customer);

        start().andExpect(status().isOk())
                .andExpect(jsonPath("$.customerFound").value(true))
                .andExpect(jsonPath("$.registrationId").value(nullValue()))
                .andExpect(jsonPath("$.contactOptions", hasSize(0)));
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM registration_sessions", Integer.class)).isZero();
    }

    @Test
    void emailRemovedDuringTheActivation_returns409() throws Exception {
        String session = verifiedSession();
        customer.setEmail(null);
        customerRepository.save(customer);

        complete(session).andExpect(status().isConflict());
    }

    // --- data accepted for a customer must be accepted for his account ---

    @Test
    void longNamesAndIdNumber_areAccepted() throws Exception {
        customer.setFirstName("F".repeat(100));
        customer.setLastName("L".repeat(100));
        customer.setIdNumber("I".repeat(30));
        customerRepository.save(customer);

        complete(verifiedSession()).andExpect(status().isCreated());
    }

    @Test
    void phoneOfAnOldCustomer_isCleaned() throws Exception {
        customer.setPhone("+212 600-00.00 02");
        customerRepository.save(customer);

        complete(verifiedSession()).andExpect(status().isCreated());

        assertThat(userRepository.findByEmail(EMAIL)).get()
                .extracting(User::getPhoneNumber).isEqualTo("+212600000002");
    }

    @Test
    void newCustomer_withABadPhone_returns400() throws Exception {
        findOrCreate("CL200009", "06 00 00", "new@example.com").andExpect(status().isBadRequest());
    }

    // --- email case ---

    @Test
    void emails_areSavedInLowerCase() throws Exception {
        findOrCreate("CL200009", PHONE, " New.Client@Example.COM ").andExpect(status().isOk());

        assertThat(jdbcTemplate.queryForObject(
                "SELECT email FROM customers WHERE id_number = 'CL200009'", String.class))
                .isEqualTo("new.client@example.com");
    }

    @Test
    void accountOfACustomerWithCapitalLetters_canLogInWithAnyCase() throws Exception {
        customer.setEmail("Client@Example.com");
        customerRepository.save(customer);
        complete(verifiedSession()).andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(EMAIL));

        login(EMAIL, PASSWORD).andExpect(status().isOk());
        login(" CLIENT@EXAMPLE.COM ", PASSWORD).andExpect(status().isOk());
    }

    // --- steps ---

    private ResultActions start() throws Exception {
        return postJson(REGISTRATION + "/start", """
                {"idType":"CIN","idNumber":"%s"}""".formatted(customer.getIdNumber()));
    }

    private String startSession() throws Exception {
        String body = start().andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.registrationId");
    }

    private ResultActions verifyContact(String session, String channel, String value) throws Exception {
        return postJson(REGISTRATION + "/verify-contact", """
                {"registrationId":"%s","channel":"%s","value":"%s"}""".formatted(session, channel, value));
    }

    private String sessionWithCode() throws Exception {
        String session = startSession();
        verifyContact(session, "EMAIL", EMAIL).andExpect(status().isNoContent());
        return session;
    }

    private ResultActions verifyCode(String session, String code) throws Exception {
        return postJson(REGISTRATION + "/verify-code", """
                {"registrationId":"%s","code":"%s"}""".formatted(session, code));
    }

    private String verifiedSession() throws Exception {
        String session = sessionWithCode();
        verifyCode(session, lastCode()).andExpect(status().isNoContent());
        return session;
    }

    private ResultActions resend(String session) throws Exception {
        return postJson(REGISTRATION + "/resend-code", """
                {"registrationId":"%s"}""".formatted(session));
    }

    private ResultActions complete(String session) throws Exception {
        return postJson(REGISTRATION + "/complete", """
                {"registrationId":"%s","password":"%s","email":"%s"}""".formatted(session, PASSWORD, EMAIL));
    }

    private ResultActions findOrCreate(String idNumber, String phone, String email) throws Exception {
        saveUser(Role.AGENT, "agent@example.com", "AG100001");
        return mockMvc.perform(bearer(json(post("/v1/api/customer/find-or-create"), """
                {"idType":"CIN","idNumber":"%s","firstName":"Omar","lastName":"Client","phone":"%s","email":"%s"}"""
                .formatted(idNumber, phone, email)), token("agent@example.com", PASSWORD)));
    }

    private String lastCode() {
        ArgumentCaptor<SendOtpRequest> request = ArgumentCaptor.forClass(SendOtpRequest.class);
        verify(notificationClient, atLeastOnce()).sendOtp(request.capture());
        return request.getValue().code();
    }

    private static String wrong(String code) {
        return code.equals("000000") ? "000001" : "000000";
    }
}
