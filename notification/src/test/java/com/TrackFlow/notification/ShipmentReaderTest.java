package com.TrackFlow.notification;

import com.TrackFlow.notification.clients.ShipmentReader;
import com.TrackFlow.notification.dtos.clients.ShipmentEmailData;
import com.TrackFlow.notification.entities.ShipmentStatus;
import com.TrackFlow.notification.exceptions.ShipmentNotFoundException;
import com.TrackFlow.notification.exceptions.ShipmentServiceUnavailableException;
import com.sun.net.httpserver.HttpServer;
import feign.FeignException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The real HTTP client, with a small server in the place of the shipment service. */
@SpringBootTest(properties = "spring.cloud.openfeign.client.config.shipment.read-timeout=300")
@ActiveProfiles("test")
class ShipmentReaderTest {

    private static final String BODY = """
            {"trackingNumber":"TF-1","status":"RETURNED","statusChangedAt":"2026-12-23T14:00:00Z",
             "deliveryMode":"HOME","expectedDeliveryDate":"2026-12-25","lastDayToCollect":null,
             "atOriginAgency":true,"givenBack":false,
             "sender":{"name":"Omar Client","email":null},"recipient":{"name":"Hind Recipient","email":"hind@example.com"},
             "origin":{"agencyName":"Guéliz","cityNameFr":"Marrakech","cityNameAr":"مراكش","address":"1 rue","phone":"+212500000001"},
             "destination":{"agencyName":"Maârif","cityNameFr":"Casablanca","cityNameAr":"الدار البيضاء","address":"2 rue","phone":"+212500000002"},
             "settlement":{"type":"RETURN_FEE","amount":35.00},"returnReason":"REFUSED"}""";

    private static final HttpServer SERVER = startServer();
    private static volatile int status;
    private static volatile Duration delay;
    private static volatile String path;
    private static volatile String authorization;

    @Autowired
    private ShipmentReader reader;
    @Autowired
    private JwtDecoder jwtDecoder;

    @DynamicPropertySource
    static void useTheServer(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.openfeign.client.config.shipment.url",
                () -> "http://localhost:" + SERVER.getAddress().getPort());
    }

    @AfterAll
    static void stopServer() {
        SERVER.stop(0);
    }

    @Test
    void data_areRead_withAShortServiceToken() {
        answer(200);

        ShipmentEmailData shipment = reader.read("TF-1");

        assertThat(shipment.status()).isEqualTo(ShipmentStatus.RETURNED);
        assertThat(shipment.sender().email()).isNull();
        assertThat(shipment.origin().cityNameAr()).isEqualTo("مراكش");
        assertThat(shipment.settlement().amount()).isEqualByComparingTo("35");
        assertThat(path).isEqualTo("/v1/api/shipment/internal/TF-1/email");
        Jwt token = jwtDecoder.decode(authorization.replace("Bearer ", ""));
        assertThat(token.getClaimAsStringList("roles")).containsExactly("SERVICE");
        assertThat(token.getExpiresAt()).isBefore(Instant.now().plus(Duration.ofMinutes(6)));
    }

    @Test
    void unknownShipment() {
        answer(404);

        assertThatThrownBy(() -> reader.read("TF-1")).isInstanceOf(ShipmentNotFoundException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {503, 504})
    void serviceUnavailable(int code) {
        answer(code);

        assertThatThrownBy(() -> reader.read("TF-1")).isInstanceOf(ShipmentServiceUnavailableException.class);
    }

    @Test
    void tooSlowAnswer_isUnavailableToo() {
        answer(200);
        delay = Duration.ofMillis(1000);

        assertThatThrownBy(() -> reader.read("TF-1")).isInstanceOf(ShipmentServiceUnavailableException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {401, 403, 500, 502})
    void theOtherErrors_areNotHidden(int code) {
        answer(code);

        assertThatThrownBy(() -> reader.read("TF-1")).isInstanceOf(FeignException.class);
    }

    private static void answer(int code) {
        status = code;
        delay = Duration.ZERO;
    }

    private static HttpServer startServer() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.createContext("/", exchange -> {
                path = exchange.getRequestURI().getPath();
                authorization = exchange.getRequestHeaders().getFirst("Authorization");
                byte[] body = BODY.getBytes(StandardCharsets.UTF_8);
                try (exchange) {
                    Thread.sleep(delay);
                    exchange.getResponseHeaders().add("Content-Type", "application/json");
                    exchange.sendResponseHeaders(status, body.length);
                    exchange.getResponseBody().write(body);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            // A slow answer must not delay the next test
            server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
