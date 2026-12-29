package com.esport.api_gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Une route sans disjoncteur vers un service arrêté (port 1 : rien n'écoute) répond 503, pas 500. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eureka.client.enabled=false", "spring.cloud.gateway.server.webflux.discovery.locator.enabled=false",
                "spring.cloud.gateway.server.webflux.routes[0].id=stopped",
                "spring.cloud.gateway.server.webflux.routes[0].uri=http://127.0.0.1:1",
                "spring.cloud.gateway.server.webflux.routes[0].predicates[0]=Path=/api/tournaments/**"})
class UnavailableServiceTest {

    @Value("${local.server.port}")
    int port;

    @Test
    void stoppedServiceIsUnavailableNotBroken() throws Exception {
        var r = HttpClient.newHttpClient().send(HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + "/api/tournaments")).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(503, r.statusCode(), r.body());
    }
}
