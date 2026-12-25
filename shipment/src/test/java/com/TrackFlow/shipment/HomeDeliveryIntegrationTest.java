package com.TrackFlow.shipment;

import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Shared steps of the tests of the home deliveries. The parcels are at the warehouse of Marrakech, for Daoudiate. */
abstract class HomeDeliveryIntegrationTest extends TransportIntegrationTest {

    protected static final String HOMES = DISPATCH_API + "/homes";
    protected static final String DRIVER_API = "/v1/api/shipment/driver";
    protected static final String DELIVERIES = DRIVER_API + "/deliveries";

    protected static final JwtRequestPostProcessor MOUNIR = driver(MOTORBIKE, "Mounir Motorbike");
    protected static final JwtRequestPostProcessor MINA = driver(OTHER_MOTORBIKE, "Mina Motorbike");
    protected static final JwtRequestPostProcessor VERA = driver(VAN, "Vera Van");
    protected static final JwtRequestPostProcessor TARIK = driver(TRUCK, "Tarik Truck");

    protected static JwtRequestPostProcessor driver(UUID userId, String name) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_DELIVERY_PERSON"))
                .jwt(token -> token.claim("userId", userId.toString()).claim("name", name));
    }

    // --- requests ---

    protected ResultActions giveHome(JwtRequestPostProcessor dispatcher, UUID driverId, String... parcels)
            throws Exception {
        clock.forward(Duration.ofMinutes(1));
        return sendAs(dispatcher, HOMES + "/give", driverParcels(driverId, parcels));
    }

    protected ResultActions confirmHome(JwtRequestPostProcessor dispatcher, UUID driverId, String... parcels)
            throws Exception {
        return sendAs(dispatcher, HOMES + "/returns", driverParcels(driverId, parcels));
    }

    protected ResultActions correctAddress(JwtRequestPostProcessor dispatcher, String parcel, String body)
            throws Exception {
        return mockMvc.perform(put(HOMES + "/" + parcel + "/address").with(dispatcher)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected ResultActions take(JwtRequestPostProcessor driver, String... parcels) throws Exception {
        return sendAs(driver, DELIVERIES + "/take", "{\"trackingNumbers\":%s}".formatted(array(parcels)));
    }

    protected ResultActions deliver(JwtRequestPostProcessor driver, String parcel) throws Exception {
        return deliver(driver, parcel, "{\"receivedBy\":\"RECIPIENT\"}");
    }

    protected ResultActions deliver(JwtRequestPostProcessor driver, String parcel, String body) throws Exception {
        return sendAs(driver, DELIVERIES + "/" + parcel + "/delivered", body);
    }

    protected ResultActions fail(JwtRequestPostProcessor driver, String parcel, String reason) throws Exception {
        return sendAs(driver, DELIVERIES + "/" + parcel + "/failed", "{\"reason\":\"%s\"}".formatted(reason));
    }

    // --- steps that must succeed ---

    protected String homeParcel(UUID destinationAgencyId, String weightKg) throws Exception {
        return trackingNumber(create(SARA, creationBody(
                UUID.randomUUID(), destinationAgencyId, "HOME", "12 rue des Tests", weightKg))
                .andExpect(status().isCreated()));
    }

    /** Ready for a home delivery in Marrakech. */
    protected String homeParcelInTheWarehouse(String roundTime, String weightKg) throws Exception {
        String parcel = homeParcel(DAOUDIATE, weightKg);
        collectAt(MARRAKECH, SARA, roundTime, parcel);
        return parcel;
    }

    protected String homeParcelInTheWarehouse() throws Exception {
        return homeParcelInTheWarehouse("09:00", "3");
    }

    /** Ready for a home delivery in Casablanca. */
    protected String homeParcelInCasablanca() throws Exception {
        String parcel = homeParcel(MAARIF, "3");
        collectAt(MARRAKECH, SARA, "09:00", parcel);
        String trip = startedTrip(MARRAKECH, "CAS", parcel);
        confirm(CASABLANCA, trip, parcel).andExpect(status().isNoContent());
        return parcel;
    }

    protected void goOut(JwtRequestPostProcessor dispatcher, String... parcels) throws Exception {
        giveHome(dispatcher, MOTORBIKE, parcels).andExpect(status().isNoContent());
        take(MOUNIR, parcels).andExpect(status().isNoContent());
    }

    /** A complete try, until the parcel is back at the warehouse. */
    protected void failedTry(JwtRequestPostProcessor dispatcher, String parcel, String reason, String next)
            throws Exception {
        goOut(dispatcher, parcel);
        fail(MOUNIR, parcel, reason).andExpect(status().isOk()).andExpect(jsonPath("$.next").value(next));
        confirmHome(dispatcher, MOTORBIKE, parcel).andExpect(status().isNoContent());
    }

    protected Map<String, Object> shipment(String parcel) {
        return jdbcTemplate.queryForMap("SELECT * FROM shipment WHERE tracking_number = ?", parcel);
    }

    private static String driverParcels(UUID driverId, String... parcels) {
        return "{\"driverId\":\"%s\",\"trackingNumbers\":%s}".formatted(driverId, array(parcels));
    }
}
