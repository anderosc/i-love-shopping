package com.backend.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.ProductRequest;

class ProductValidationServiceTest {

    private final ProductValidationService service = new ProductValidationService();

    @Test
    void acceptsValidProductValues() {
        assertDoesNotThrow(() -> service.validate(request(new BigDecimal("9.99"), 3, new BigDecimal("4.5"))));
    }

    @Test
    void rejectsZeroOrNegativePrice() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.validate(request(BigDecimal.ZERO, 3, new BigDecimal("4.5"))));

        assertEquals(400, exception.getStatusCode().value());
        assertEquals("Price must be greater than zero.", exception.getReason());
    }

    @Test
    void rejectsNegativeStockQuantity() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.validate(request(new BigDecimal("9.99"), -1, new BigDecimal("4.5"))));

        assertEquals(400, exception.getStatusCode().value());
        assertEquals("Stock quantity cannot be negative.", exception.getReason());
    }

    @Test
    void rejectsRatingsOutsideTheAllowedRange() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.validate(request(new BigDecimal("9.99"), 3, new BigDecimal("5.01"))));

        assertEquals(400, exception.getStatusCode().value());
        assertEquals("Rating must be between 0 and 5.", exception.getReason());
    }

    private ProductRequest request(BigDecimal price, Integer stockQuantity, BigDecimal rating) {
        return new ProductRequest(1L, null, "Example", "Product", "product", "SKU-1", "Description",
                price, rating, stockQuantity, null, null, null, null, null, null, null, null, true);
    }
}
