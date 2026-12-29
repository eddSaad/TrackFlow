package com.TrackFlow.shipment;

import com.TrackFlow.shipment.clients.IdentityClient;
import com.TrackFlow.shipment.clients.NetworkClient;
import com.TrackFlow.shipment.dtos.clients.AgencyResponse;
import com.TrackFlow.shipment.dtos.clients.CustomerResponse;
import com.TrackFlow.shipment.dtos.clients.DistanceResponse;
import com.TrackFlow.shipment.entities.OutboxEvent;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.events.OutboxRelay;
import com.TrackFlow.shipment.events.ShipmentOutbox;
import com.TrackFlow.shipment.pricing.PriceCalculator;
import com.TrackFlow.shipment.pricing.PricingProperties;
import com.TrackFlow.shipment.repositories.OutboxEventRepository;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import com.TrackFlow.shipment.services.interfaces.TrackingNumberGenerator;
import com.jayway.jsonpath.JsonPath;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import feign.Response;
import feign.RetryableException;
import feign.Target;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Shared set-up: real security rules and real transactions on H2, on Wednesday 23 December 2026 at 14:00.
 * Only the other services and the sending to Kafka are mocked.
 * The tests are not transactional, so a commit or a rollback of the application is really seen.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ShipmentIntegrationTest.ClockConfiguration.class)
abstract class ShipmentIntegrationTest {

    protected static final String AGENT_API = "/v1/api/shipment/agent";
    protected static final UUID GUELIZ = UUID.randomUUID();
    protected static final UUID MAARIF = UUID.randomUUID();
    protected static final UUID CLOSED_AGENCY = UUID.randomUUID();
    protected static final UUID CUSTOMER_ID = UUID.randomUUID();

    private static final PriceCalculator PRICES = new PriceCalculator(new PricingProperties(
            new BigDecimal("25"), new BigDecimal("5"), new BigDecimal("3"), new BigDecimal("10"), 300,
            new BigDecimal("20"), new BigDecimal("20"), new BigDecimal("20")));

    protected static final JwtRequestPostProcessor SARA = agent("Sara Agent", GUELIZ);
    protected static final JwtRequestPostProcessor AGENT_OF_MAARIF = agent("Nadia Other", MAARIF);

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
    protected ShipmentRepository shipmentRepository;
    @Autowired
    protected OutboxEventRepository outboxEventRepository;
    @Autowired
    protected JdbcTemplate jdbcTemplate;
    @MockitoSpyBean
    protected TrackingNumberGenerator trackingNumberGenerator;
    @MockitoSpyBean
    protected ShipmentOutbox shipmentOutbox;
    @MockitoSpyBean
    protected PricingProperties pricingProperties;
    @MockitoBean
    protected IdentityClient identityClient;
    @MockitoBean
    protected NetworkClient networkClient;
    @MockitoBean
    private OutboxRelay outboxRelay;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void prepareDatabaseAndServices() {
        clock.set(LocalDateTime.of(2026, 12, 23, 14, 0));
        jdbcTemplate.update("DELETE FROM collection_request");
        jdbcTemplate.update("DELETE FROM delivery_try");
        jdbcTemplate.update("DELETE FROM recipient_call");
        jdbcTemplate.update("DELETE FROM transport_line");
        jdbcTemplate.update("DELETE FROM transport");
        outboxEventRepository.deleteAll();
        shipmentRepository.deleteAll();
        when(networkClient.getAgency(GUELIZ)).thenReturn(new AgencyResponse(GUELIZ, "Agence Guéliz", "MAR", "1 rue du Test", "+212500000001", true));
        when(networkClient.getAgency(MAARIF)).thenReturn(new AgencyResponse(MAARIF, "Agence Maârif", "CAS", "1 rue du Test", "+212500000001", true));
        when(networkClient.getAgency(CLOSED_AGENCY))
                .thenReturn(new AgencyResponse(CLOSED_AGENCY, "Agence fermée", "CAS", "1 rue du Test", "+212500000001", false));
        when(networkClient.getDistance("MAR", "CAS")).thenReturn(new DistanceResponse(285));
        when(networkClient.getDistance("MAR", "MAR")).thenReturn(new DistanceResponse(0));
        when(identityClient.findOrCreateCustomer(any()))
                .thenReturn(new CustomerResponse(CUSTOMER_ID, "Omar", "Client", "+212600000002", "client@example.com"));
    }

    protected static JwtRequestPostProcessor agent(String name, UUID agencyId) {
        UUID userId = UUID.randomUUID();
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_AGENT")).jwt(token -> {
            token.claim("userId", userId.toString()).claim("name", name);
            if (agencyId != null) {
                token.claim("agencyId", agencyId.toString()).claim("cityCode", agencyId.equals(MAARIF) ? "CAS" : "MAR");
            }
        });
    }

    protected static JwtRequestPostProcessor customer(UUID customerId) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))
                .jwt(token -> token.claim("customerId", customerId.toString()));
    }

    protected static String creationBody(UUID requestId, UUID destinationAgencyId, String deliveryMode,
                                         String streetAddress, String weightKg) {
        return creationBody(requestId, destinationAgencyId, deliveryMode, streetAddress, weightKg,
                rightPrice(destinationAgencyId, deliveryMode, weightKg));
    }

    protected static String creationBody(UUID requestId, UUID destinationAgencyId, String deliveryMode,
                                         String streetAddress, String weightKg, String cashReceived) {
        return """
                {"requestId":"%s",
                 "sender":{"idType":"CIN","idNumber":"CL200001","firstName":"Omar","lastName":"Client",
                           "phone":"+212600000002","email":"client@example.com"},
                 "recipient":{"name":"Hind Recipient","phone":"0611111111","email":"hind@example.com"},
                 "destinationAgencyId":"%s","deliveryMode":"%s","streetAddress":%s,"weightKg":%s,
                 "cashReceived":%s}"""
                .formatted(requestId, destinationAgencyId, deliveryMode,
                        streetAddress == null ? null : '"' + streetAddress + '"', weightKg, cashReceived);
    }

    private static String rightPrice(UUID destinationAgencyId, String deliveryMode, String weightKg) {
        BigDecimal weight = weightKg.equals("null") ? BigDecimal.ONE : new BigDecimal(weightKg);
        int distanceKm = destinationAgencyId.equals(MAARIF) ? 285 : 0;
        return PRICES.calculate(distanceKm, weight, DeliveryMode.valueOf(deliveryMode), false).total().toPlainString();
    }

    protected static String homeDeliveryBody(UUID requestId) {
        return creationBody(requestId, MAARIF, "HOME", "12 rue des Tests", "12");
    }

    protected ResultActions postAs(JwtRequestPostProcessor user, String path, String body) throws Exception {
        return mockMvc.perform(post(AGENT_API + path).with(user).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected ResultActions create(JwtRequestPostProcessor user, String body) throws Exception {
        return postAs(user, "", body);
    }

    protected ResultActions readAs(JwtRequestPostProcessor user, String trackingNumber) throws Exception {
        return mockMvc.perform(get(AGENT_API + "/" + trackingNumber).with(user));
    }

    protected ResultActions cancel(JwtRequestPostProcessor user, String trackingNumber, String refund) throws Exception {
        return postAs(user, "/" + trackingNumber + "/cancel", "{\"refund\":" + refund + "}");
    }

    protected ResultActions giveBack(JwtRequestPostProcessor user, String trackingNumber, String amount) throws Exception {
        return postAs(user, "/" + trackingNumber + "/give-back", "{\"amount\":" + amount + "}");
    }

    /** The cash events of a shipment: type and amount. */
    protected List<String> cashEvents(String trackingNumber) {
        return outboxEventRepository.findAll().stream()
                .filter(event -> event.getEventType().equals("SHIPMENT_CASH"))
                .filter(event -> event.getAggregateId().equals(trackingNumber))
                .map(OutboxEvent::getPayload)
                .map(payload -> payload.replaceFirst(".*\"type\":\"(\\w+)\",\"amount\":([\\d.]+),.*", "$1 $2"))
                .toList();
    }

    /** A new shipment of Sara, from Guéliz to Maârif. */
    protected String createdTrackingNumber() throws Exception {
        return trackingNumber(create(SARA, homeDeliveryBody(UUID.randomUUID())).andExpect(status().isCreated()));
    }

    protected static String trackingNumber(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.trackingNumber");
    }

    protected static FeignException answer(int status, Class<?> client, String service) {
        return FeignException.errorStatus("call",
                Response.builder().status(status).request(request(client, service)).headers(Map.of()).build());
    }

    protected static FeignException noAnswer(Class<?> client, String service) {
        return new RetryableException(-1, "timeout", Request.HttpMethod.GET, (Long) null, request(client, service));
    }

    private static Request request(Class<?> client, String service) {
        RequestTemplate template = new RequestTemplate();
        template.feignTarget(new Target.HardCodedTarget<>(client, service, "http://" + service));
        return Request.create(Request.HttpMethod.GET, "/", Map.of(), null, template);
    }
}
