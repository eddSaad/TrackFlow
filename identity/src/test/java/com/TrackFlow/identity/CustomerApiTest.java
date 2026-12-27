package com.TrackFlow.identity;

import com.TrackFlow.identity.entities.Customer;
import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CustomerApiTest extends IdentityIntegrationTest {

    private static final String AGENT_EMAIL = "agent@example.com";
    private static final String ID_NUMBER = "CL200001";
    private static final String PHONE = "+212600000002";
    private static final String NEW_PHONE = "+212600000003";
    private static final String EMAIL = "client@example.com";

    private String agentToken;

    @BeforeEach
    void logInAgent() throws Exception {
        saveUser(Role.AGENT, AGENT_EMAIL, "AG100001");
        agentToken = token(AGENT_EMAIL, PASSWORD);
    }

    // --- search ---

    @Test
    void search_returnsTheCustomer_withAnyWritingOfTheId() throws Exception {
        Customer customer = saveCustomer(ID_NUMBER, PHONE, EMAIL);

        search(" cl200001 ", agentToken).andExpect(status().isOk())
                .andExpect(content().json("""
                        {"id":"%s","firstName":"Omar","lastName":"Client","phone":"%s","email":"%s"}"""
                        .formatted(customer.getId(), PHONE, EMAIL)));
    }

    @Test
    void search_withAnUnknownId_returns404() throws Exception {
        search(ID_NUMBER, agentToken).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Customer not found"));
    }

    @Test
    void search_withoutIdNumber_returns400() throws Exception {
        search(" ", agentToken).andExpect(status().isBadRequest());
    }

    @Test
    void search_isReservedForAgents() throws Exception {
        saveUser(Role.CUSTOMER, "customer@example.com", "CU100001");

        search(ID_NUMBER, token("customer@example.com", PASSWORD)).andExpect(status().isForbidden());
        postJson("/v1/api/customer/search", searchBody(ID_NUMBER)).andExpect(status().isUnauthorized());
    }

    // --- find or create ---

    @Test
    void unknownId_createsTheCustomer_withANormalizedId() throws Exception {
        findOrCreate(" cl200001 ", "Omar", "Client", PHONE, EMAIL).andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(onlyCustomer().getId().toString()))
                .andExpect(jsonPath("$.firstName").value("Omar"))
                .andExpect(jsonPath("$.lastName").value("Client"))
                .andExpect(jsonPath("$.phone").value(PHONE))
                .andExpect(jsonPath("$.email").value(EMAIL));

        assertThat(onlyCustomer().getIdNumber()).isEqualTo(ID_NUMBER);
    }

    @Test
    void sameIdInAnotherWriting_isTheSameCustomer() throws Exception {
        findOrCreate("cl200001", "Omar", "Client", PHONE, EMAIL).andExpect(status().isOk());
        findOrCreate("CL200001", "Omar", "Client", PHONE, EMAIL).andExpect(status().isOk());

        assertThat(customerRepository.count()).isEqualTo(1);
    }

    @ParameterizedTest(name = "[{0}] [{1}]")
    @CsvSource(ignoreLeadingAndTrailingWhitespace = false, value = {
            "Ali Reda,El Fassi",
            "ALI REDA,el fassi",
            "Alí  Réda, El  Fàssi "
    })
    void knownIdWithTheSameName_savesTheNewPhoneAndEmail(String firstName, String lastName) throws Exception {
        Customer customer = saveCustomer(ID_NUMBER, PHONE, EMAIL);
        customer.setFirstName("Ali Réda");
        customer.setLastName("El Fassi");
        customerRepository.save(customer);

        findOrCreate(ID_NUMBER, firstName, lastName, NEW_PHONE, "new@example.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(customer.getId().toString()))
                .andExpect(jsonPath("$.firstName").value("Ali Réda"))
                .andExpect(jsonPath("$.phone").value(NEW_PHONE));

        assertThat(onlyCustomer().getPhone()).isEqualTo(NEW_PHONE);
        assertThat(onlyCustomer().getEmail()).isEqualTo("new@example.com");
    }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({"Karim,Client", "Omar,Other", "Client,Omar"})
    void knownIdWithAnotherName_returns409_andChangesNothing(String firstName, String lastName) throws Exception {
        saveCustomer(ID_NUMBER, PHONE, EMAIL);

        findOrCreate(ID_NUMBER, firstName, lastName, NEW_PHONE, "new@example.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This ID belongs to another name"))
                .andExpect(content().string(not(containsString("Omar"))));

        assertThat(onlyCustomer().getPhone()).isEqualTo(PHONE);
        assertThat(onlyCustomer().getEmail()).isEqualTo(EMAIL);
    }

    @Test
    void newCustomerWithoutEmail_hasANullEmail() throws Exception {
        findOrCreate(ID_NUMBER, "Omar", "Client", PHONE, "").andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(nullValue()));
    }

    @Test
    void emptyEmail_keepsTheSavedOne() throws Exception {
        saveCustomer(ID_NUMBER, PHONE, EMAIL);

        findOrCreate(ID_NUMBER, "Omar", "Client", NEW_PHONE, "").andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL));

        assertThat(onlyCustomer().getPhone()).isEqualTo(NEW_PHONE);
        assertThat(onlyCustomer().getEmail()).isEqualTo(EMAIL);
    }

    @Test
    void newEmail_doesNotChangeTheLoginEmail() throws Exception {
        User account = saveUser(Role.CUSTOMER, EMAIL, ID_NUMBER);
        Customer customer = saveCustomer(ID_NUMBER, PHONE, EMAIL);
        customer.setUser(account);
        customerRepository.save(customer);

        findOrCreate(ID_NUMBER, "Omar", "Client", PHONE, "new@example.com").andExpect(status().isOk());

        assertThat(onlyCustomer().getEmail()).isEqualTo("new@example.com");
        login(EMAIL, PASSWORD).andExpect(status().isOk());
    }

    @Test
    void simultaneousRequests_createOneCustomer() throws Exception {
        CyclicBarrier start = new CyclicBarrier(2);
        Callable<Integer> request = () -> {
            start.await();
            return findOrCreate(ID_NUMBER, "Omar", "Client", PHONE, EMAIL).andReturn().getResponse().getStatus();
        };

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            for (Future<Integer> status : executor.invokeAll(List.of(request, request))) {
                assertThat(status.get()).isEqualTo(200);
            }
        }

        assertThat(customerRepository.count()).isEqualTo(1);
    }

    // --- steps ---

    private Customer onlyCustomer() {
        List<Customer> customers = customerRepository.findAll();
        assertThat(customers).hasSize(1);
        return customers.getFirst();
    }

    private static String searchBody(String idNumber) {
        return """
                {"idType":"CIN","idNumber":"%s"}""".formatted(idNumber);
    }

    private ResultActions search(String idNumber, String token) throws Exception {
        return mockMvc.perform(bearer(json(post("/v1/api/customer/search"), searchBody(idNumber)), token));
    }

    private ResultActions findOrCreate(String idNumber, String firstName, String lastName, String phone, String email)
            throws Exception {
        return mockMvc.perform(bearer(json(post("/v1/api/customer/find-or-create"), """
                {"idType":"CIN","idNumber":"%s","firstName":"%s","lastName":"%s","phone":"%s","email":"%s"}"""
                .formatted(idNumber, firstName, lastName, phone, email)), agentToken));
    }
}
