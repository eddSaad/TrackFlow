package com.TrackFlow.shipment;

import com.TrackFlow.shipment.dtos.clients.AgencyResponse;
import com.TrackFlow.shipment.dtos.clients.DriverResponse;
import com.TrackFlow.shipment.entities.enums.DriverType;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Shared steps of the tests that move parcels. Guéliz and Daoudiate are in Marrakech, Maârif is in Casablanca. */
abstract class TransportIntegrationTest extends ShipmentIntegrationTest {

    protected static final String DISPATCH_API = "/v1/api/shipment/dispatch";
    protected static final String DESK_API = AGENT_API + "/desk";
    protected static final UUID DAOUDIATE = UUID.randomUUID();
    protected static final UUID VAN = UUID.randomUUID();
    protected static final UUID OTHER_VAN = UUID.randomUUID();
    protected static final UUID TRUCK = UUID.randomUUID();
    protected static final UUID OTHER_TRUCK = UUID.randomUUID();
    protected static final UUID MOTORBIKE = UUID.randomUUID();
    protected static final UUID OTHER_MOTORBIKE = UUID.randomUUID();

    protected static final JwtRequestPostProcessor AGENT_OF_DAOUDIATE = agent("Dounia Agent", DAOUDIATE);
    protected static final JwtRequestPostProcessor MARRAKECH = dispatcher("Driss Dispatcher", "MAR");
    protected static final JwtRequestPostProcessor CASABLANCA = dispatcher("Karim Dispatcher", "CAS");

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @BeforeEach
    void prepareDrivers() {
        when(networkClient.getAgency(DAOUDIATE))
                .thenReturn(new AgencyResponse(DAOUDIATE, "Agence Daoudiate", "MAR", "1 rue du Test", "+212500000001", true));
        when(identityClient.getDrivers()).thenReturn(List.of(
                new DriverResponse(VAN, "Vera", "Van", DriverType.VAN),
                new DriverResponse(OTHER_VAN, "Victor", "Van", DriverType.VAN),
                new DriverResponse(TRUCK, "Tarik", "Truck", DriverType.INTERCITY),
                new DriverResponse(OTHER_TRUCK, "Tina", "Truck", DriverType.INTERCITY),
                new DriverResponse(MOTORBIKE, "Mounir", "Motorbike", DriverType.MOTORBIKE),
                new DriverResponse(OTHER_MOTORBIKE, "Mina", "Motorbike", DriverType.MOTORBIKE)));
    }

    protected static JwtRequestPostProcessor dispatcher(String name, String cityCode) {
        UUID userId = UUID.randomUUID();
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER")).jwt(token -> token
                .claim("userId", userId.toString()).claim("name", name).claim("cityCode", cityCode));
    }

    // --- requests ---

    protected ResultActions getAs(JwtRequestPostProcessor user, String url) throws Exception {
        return mockMvc.perform(MockMvcRequestBuilders.get(url).with(user));
    }

    protected ResultActions sendAs(JwtRequestPostProcessor user, String url, String body) throws Exception {
        return mockMvc.perform(MockMvcRequestBuilders.post(url)
                .with(user).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected ResultActions act(JwtRequestPostProcessor agent, String parcel, String action) throws Exception {
        return sendAs(agent, AGENT_API + "/" + parcel + "/" + action, "");
    }

    protected ResultActions startRound(JwtRequestPostProcessor dispatcher, String time, UUID driverId) throws Exception {
        return sendAs(dispatcher, DISPATCH_API + "/rounds",
                "{\"time\":\"%s\",\"driverId\":\"%s\"}".formatted(time, driverId));
    }

    protected ResultActions startTrip(JwtRequestPostProcessor dispatcher, String city, UUID driverId, String... parcels)
            throws Exception {
        return sendAs(dispatcher, DISPATCH_API + "/trips",
                "{\"destinationCityCode\":\"%s\",\"driverId\":\"%s\",\"trackingNumbers\":%s}"
                        .formatted(city, driverId, array(parcels)));
    }

    protected ResultActions confirm(JwtRequestPostProcessor dispatcher, String transport, String... parcels)
            throws Exception {
        return sendAs(dispatcher, DISPATCH_API + "/arrivals/" + transport,
                "{\"trackingNumbers\":%s}".formatted(array(parcels)));
    }

    protected ResultActions give(JwtRequestPostProcessor agent, String round, String... parcels) throws Exception {
        return sendAs(agent, DESK_API + "/give",
                "{\"roundId\":\"%s\",\"trackingNumbers\":%s}".formatted(round, array(parcels)));
    }

    protected ResultActions receive(JwtRequestPostProcessor agent, String... parcels) throws Exception {
        return sendAs(agent, DESK_API + "/receive", "{\"trackingNumbers\":%s}".formatted(array(parcels)));
    }

    // --- steps that must succeed ---

    protected String parcel(UUID destinationAgencyId) throws Exception {
        return trackingNumber(create(SARA, creationBody(UUID.randomUUID(), destinationAgencyId, "AGENCY", null, "3"))
                .andExpect(status().isCreated()));
    }

    protected String startedRound(JwtRequestPostProcessor dispatcher, String time) throws Exception {
        return id(startRound(dispatcher, time, VAN).andExpect(status().isCreated()));
    }

    protected String startedTrip(JwtRequestPostProcessor dispatcher, String city, String... parcels) throws Exception {
        return id(startTrip(dispatcher, city, TRUCK, parcels).andExpect(status().isCreated()));
    }

    /** The van takes the parcels of this agency and brings them to the warehouse. */
    protected void collectAt(JwtRequestPostProcessor dispatcher, JwtRequestPostProcessor agent, String time,
                             String... parcels) throws Exception {
        String round = startedRound(dispatcher, time);
        give(agent, round, parcels).andExpect(status().isNoContent());
        confirm(dispatcher, round, parcels).andExpect(status().isNoContent());
    }

    /** The van brings the parcels of the warehouse to this agency, then comes back. */
    protected void bringTo(JwtRequestPostProcessor dispatcher, JwtRequestPostProcessor agent, String time,
                           String... parcels) throws Exception {
        String round = startedRound(dispatcher, time);
        receive(agent, parcels).andExpect(status().isNoContent());
        confirm(dispatcher, round).andExpect(status().isNoContent());
    }

    /** From Guéliz to the desk of Maârif, READY_TO_COLLECT. */
    protected void moveToMaarif(String parcel) throws Exception {
        collectAt(MARRAKECH, SARA, "12:00", parcel);
        String trip = startedTrip(MARRAKECH, "CAS", parcel);
        confirm(CASABLANCA, trip, parcel).andExpect(status().isNoContent());
        bringTo(CASABLANCA, AGENT_OF_MAARIF, "12:00", parcel);
    }

    // --- checks ---

    protected void assertPlace(String parcel, String status, String locationType, String cityCode) {
        assertThat(jdbcTemplate.queryForMap("SELECT * FROM shipment WHERE tracking_number = ?", parcel))
                .containsEntry("status", status)
                .containsEntry("location_type", locationType)
                .containsEntry("location_city_code", cityCode);
    }

    /** The lines of the history: status, type of place, name of the place, city. */
    protected List<String> history(String parcel) {
        return jdbcTemplate.queryForList("""
                SELECT to_status || ' ' || place_type || ' ' || COALESCE(place, '-') || ' ' || city_code
                FROM shipment_status_history WHERE shipment_id = ?""", String.class, parcel);
    }

    protected long statusEvents(String parcel) {
        return outboxEventRepository.findAll().stream()
                .filter(event -> event.getAggregateId().equals(parcel))
                .filter(event -> event.getEventType().equals("SHIPMENT_STATUS_CHANGED"))
                .count();
    }

    protected long countQueries(JwtRequestPostProcessor user, String url) throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        getAs(user, url).andExpect(status().isOk());
        long queries = statistics.getPrepareStatementCount();
        statistics.setStatisticsEnabled(false);
        return queries;
    }

    private static String id(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    protected static String array(String... values) {
        return Arrays.stream(values).map(value -> '"' + value + '"').collect(Collectors.joining(",", "[", "]"));
    }
}
