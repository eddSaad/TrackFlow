package org.trackflow.gateway;

import org.junit.jupiter.api.Test;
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
class NetworkRouteTests {

    @LocalServerPort
    private int port;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void networkRoute_withoutToken_returns401() throws Exception {
        assertThat(send(request()).statusCode()).isEqualTo(401);
    }

    @Test
    void networkRoute_whenServiceIsDown_returnsTheFallback() throws Exception {
        when(jwtDecoder.decode("test")).thenReturn(Jwt.withTokenValue("test")
                .header("alg", "none").subject("user").claim("roles", List.of("AGENT")).build());

        HttpResponse<String> response = send(request().header("Authorization", "Bearer test"));

        assertThat(response.statusCode()).isEqualTo(503);
        assertThat(response.body()).contains("\"service\":\"network\"");
    }

    private HttpRequest.Builder request() {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/v1/api/network/regions"));
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws IOException, InterruptedException {
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}
