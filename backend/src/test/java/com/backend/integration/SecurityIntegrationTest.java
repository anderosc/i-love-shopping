package com.backend.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SecurityIntegrationTest {

    @Value("${local.server.port}")
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void allowsAnonymousCatalogAccess() throws Exception {
        HttpResponse<String> response = get("/api/products");

        assertEquals(200, response.statusCode());
    }

    @Test
    void rejectsAnonymousAccessToProtectedProfile() throws Exception {
        HttpResponse<String> response = get("/api/users/hello");

        assertEquals(401, response.statusCode());
    }

    @Test
    void issuesCsrfCookieForFrontendRequests() throws Exception {
        HttpResponse<String> response = get("/api/users/token");

        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("set-cookie")
                .orElseThrow()
                .contains("XSRF-TOKEN="));
    }

    @Test
    void rejectsStateChangingRequestsWithoutCsrfToken() throws Exception {
        HttpResponse<String> response = post("/api/users/register", "{}");

        assertEquals(403, response.statusCode());
    }

    @Test
    void acceptsTheCsrfCookieValueWhenSentInTheCsrfHeader() throws Exception {
        HttpResponse<String> tokenResponse = get("/api/users/token");
        String csrfCookie = tokenResponse.headers().firstValue("set-cookie")
                .orElseThrow()
                .split(";", 2)[0];
        String csrfToken = csrfCookie.split("=", 2)[1];

        HttpResponse<String> response = httpClient.send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/users/register"))
                        .header("Content-Type", "application/json")
                        .header("Cookie", csrfCookie)
                        .header("X-XSRF-TOKEN", csrfToken)
                        .POST(HttpRequest.BodyPublishers.ofString("{}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(400, response.statusCode());
    }

    private HttpResponse<String> get(String path) throws Exception {
        return httpClient.send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        return httpClient.send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
