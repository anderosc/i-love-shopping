package com.backend.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ProductApiIntegrationTest {

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${local.server.port}")
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void returnsProductsThroughCatalogApi() throws Exception {
        HttpResponse<String> response = get("/api/products");

        assertEquals(200, response.statusCode());
        JsonNode products = objectMapper.readTree(response.body());
        assertTrue(products.isArray());
        assertFalse(products.isEmpty());
        assertTrue(products.get(0).hasNonNull("name"));
    }

    @Test
    void appliesBrandAndPriceFiltersThroughCatalogApi() throws Exception {
        HttpResponse<String> response = get("/api/products?brand=Apple&minPrice=30.00&maxPrice=50.00");

        assertEquals(200, response.statusCode());
        for (JsonNode product : objectMapper.readTree(response.body())) {
            assertEquals("Apple", product.get("brand").asText());
            assertTrue(product.get("price").decimalValue().doubleValue() >= 30.0);
            assertTrue(product.get("price").decimalValue().doubleValue() <= 50.0);
        }
    }

    private HttpResponse<String> get(String path) throws Exception {
        return httpClient.send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
