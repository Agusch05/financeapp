package com.agustin.financeapp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;

class FinanceappApplicationTests {

    @Test
    void servesTheLoginPageOnStartup() throws Exception {
        try (var context = SpringApplication.run(FinanceappApplication.class,
                "--server.address=127.0.0.1", "--server.port=0",
                "--spring.datasource.url=jdbc:h2:mem:financeapp_smoke");
                var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            assertEquals(ZoneId.of("America/Montevideo"), context.getBean(Clock.class).getZone());
            int port = context.getEnvironment().getRequiredProperty("local.server.port", Integer.class);
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/login.html"))
                    .timeout(Duration.ofSeconds(5))
                    .build();

            assertEquals(200, client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode());
        }
    }
}
