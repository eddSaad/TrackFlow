package org.trackflow.gateway;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "eureka.client.enabled=false")
class RouteTests {

    @LocalServerPort
    private int port;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @ParameterizedTest
    @CsvSource({"/v1/api/network/regions", "/v1/api/staff", "/v1/api/payment/agent/day",
            "/v1/api/network/cities/MAR", "/v1/api/shipment/public", "/v1/api/shipment/public/TF-1/email",
            "/v1/api/shipment/internal/TF-1/email", "/v1/api/shipment/client"})
    void route_withoutToken_returns401(String path) throws Exception {
        assertThat(send(request(path)).statusCode()).isEqualTo(401);
    }

    @ParameterizedTest
    @CsvSource({"/v1/api/network/regions, network", "/v1/api/staff, identity", "/v1/api/payment/agent/day, payment"})
    void route_whenServiceIsDown_returnsTheFallback(String path, String service) throws Exception {
        when(jwtDecoder.decode("test")).thenReturn(Jwt.withTokenValue("test")
                .header("alg", "none").subject("user").claim("roles", List.of("AGENT")).build());

        HttpResponse<String> response = send(request(path).header("Authorization", "Bearer test"));

        assertThat(response.statusCode()).isEqualTo(503);
        assertThat(response.body()).contains("\"service\":\"" + service + "\"");
    }

    /** The services are down here: the fallback shows that the gateway accepted the request. */
    @ParameterizedTest
    @CsvSource({"/v1/api/shipment/public/TF-1, shipment", "/v1/api/network/cities, network"})
    void publicUrl_isAcceptedWithoutToken_forGetOnly(String path, String service) throws Exception {
        HttpResponse<String> response = send(request(path));
        assertThat(response.statusCode()).isEqualTo(503);
        assertThat(response.body()).contains("\"service\":\"" + service + "\"");

        assertThat(send(request(path).POST(HttpRequest.BodyPublishers.noBody())).statusCode()).isEqualTo(401);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws IOException, InterruptedException {
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}
