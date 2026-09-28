package com.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.ProductRequest;
import com.backend.entity.ProductImportJob;
import com.backend.entity.User;
import com.backend.repository.ProductImportJobRepository;

class ProductImportServiceTest {
    private ProductImportJobRepository productImportJobRepository;
    private ProductService productService;
    private ProductImportService productImportService;

    @BeforeEach
    void setUp() {
        productImportJobRepository = mock(ProductImportJobRepository.class);
        productService = mock(ProductService.class);
        productImportService = new ProductImportService(productImportJobRepository, productService);
        when(productImportJobRepository.save(any(ProductImportJob.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void importsCsvWithoutProductId() {
        String csv = "categoryId,name,slug,sku,price,stockQuantity\n"
                + "1,Sample Product,sample-product,SKU-001,49.99,25\n";
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "products.csv",
                "text/csv",
                csv.getBytes(StandardCharsets.UTF_8));

        var response = productImportService.importProducts(file, new User());

        ArgumentCaptor<ProductRequest> requestCaptor = ArgumentCaptor.forClass(ProductRequest.class);
        verify(productService).create(requestCaptor.capture());
        assertEquals(1L, requestCaptor.getValue().categoryId());
        assertEquals("SKU-001", requestCaptor.getValue().sku());
        assertEquals(1, response.successfulRows());
    }

    @Test
    void importsJsonWithoutProductId() {
        String json = """
                [{
                  "categoryId": 1,
                  "name": "Sample Product",
                  "slug": "sample-product",
                  "sku": "SKU-001",
                  "price": 49.99,
                  "stockQuantity": 25
                }]
                """;
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "products.json",
                "application/json",
                json.getBytes(StandardCharsets.UTF_8));

        var response = productImportService.importProducts(file, new User());

        ArgumentCaptor<ProductRequest> requestCaptor = ArgumentCaptor.forClass(ProductRequest.class);
        verify(productService).create(requestCaptor.capture());
        assertEquals(1L, requestCaptor.getValue().categoryId());
        assertEquals("SKU-001", requestCaptor.getValue().sku());
        assertEquals(1, response.successfulRows());
    }

    @Test
    void importsCsvDimensionsAndTreatsEmptyValuesAsNull() {
        String csv = "categoryId,name,slug,sku,price,weightKg,weightLb,lengthCm,widthCm,heightCm,lengthIn,widthIn,heightIn\n"
                + "1,Sample Product,sample-product,SKU-001,49.99,1.25,,30.5,20,,12.01,,\n";
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "products.csv",
                "text/csv",
                csv.getBytes(StandardCharsets.UTF_8));

        var response = productImportService.importProducts(file, new User());

        ArgumentCaptor<ProductRequest> requestCaptor = ArgumentCaptor.forClass(ProductRequest.class);
        verify(productService).create(requestCaptor.capture());
        ProductRequest request = requestCaptor.getValue();
        assertEquals(new BigDecimal("1.25"), request.weightKg());
        assertNull(request.weightLb());
        assertEquals(new BigDecimal("30.5"), request.lengthCm());
        assertEquals(new BigDecimal("20"), request.widthCm());
        assertNull(request.heightCm());
        assertEquals(new BigDecimal("12.01"), request.lengthIn());
        assertNull(request.widthIn());
        assertNull(request.heightIn());
        assertEquals(1, response.successfulRows());
    }

    @Test
    void importsJsonDimensionsAndTreatsEmptyStringsAsNull() {
        String json = """
                [{
                  "categoryId": 1,
                  "name": "Sample Product",
                  "slug": "sample-product",
                  "sku": "SKU-001",
                  "price": 49.99,
                  "weightKg": 1.25,
                  "weightLb": "",
                  "lengthCm": 30.5,
                  "widthCm": "",
                  "heightCm": "",
                  "lengthIn": "",
                  "widthIn": "",
                  "heightIn": ""
                }]
                """;
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "products.json",
                "application/json",
                json.getBytes(StandardCharsets.UTF_8));

        var response = productImportService.importProducts(file, new User());

        ArgumentCaptor<ProductRequest> requestCaptor = ArgumentCaptor.forClass(ProductRequest.class);
        verify(productService).create(requestCaptor.capture());
        ProductRequest request = requestCaptor.getValue();
        assertEquals(new BigDecimal("1.25"), request.weightKg());
        assertNull(request.weightLb());
        assertEquals(new BigDecimal("30.5"), request.lengthCm());
        assertNull(request.widthCm());
        assertNull(request.heightIn());
        assertEquals(1, response.successfulRows());
    }

    @Test
    void rejectsCsvWithManuallySuppliedProductId() {
        String csv = "product_id,category_id,name,slug,sku,price\n"
                + "99,1,Sample Product,sample-product,SKU-001,49.99\n";
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "products.csv",
                "text/csv",
                csv.getBytes(StandardCharsets.UTF_8));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> productImportService.importProducts(file, new User()));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Product IDs must be omitted because they are generated automatically.", exception.getReason());
    }

    @Test
    void rejectsJsonWithManuallySuppliedProductId() {
        String json = """
                [{
                  "productId": 99,
                  "categoryId": 1,
                  "name": "Sample Product",
                  "slug": "sample-product",
                  "sku": "SKU-001",
                  "price": 49.99
                }]
                """;
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "products.json",
                "application/json",
                json.getBytes(StandardCharsets.UTF_8));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> productImportService.importProducts(file, new User()));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Product IDs must be omitted because they are generated automatically.", exception.getReason());
    }
}