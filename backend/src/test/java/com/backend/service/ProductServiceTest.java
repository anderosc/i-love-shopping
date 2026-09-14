package com.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.ProductRequest;
import com.backend.dto.ProductResponse;
import com.backend.entity.Category;
import com.backend.entity.Product;
import com.backend.repository.CategoryRepository;
import com.backend.repository.ProductRepository;

class ProductServiceTest {

    private ProductRepository productRepository;
    private CategoryRepository categoryRepository;
    private ProductService productService;

    @BeforeEach
    void setUp() {
        productRepository = mock(ProductRepository.class);
        categoryRepository = mock(CategoryRepository.class);
        productService = new ProductService(productRepository, categoryRepository, new ProductValidationService());
    }

    @Test
    void createsProductWithSafeDefaults() {
        Category category = new Category();
        category.setId(5L);
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            product.setId(10L);
            return product;
        });

        ProductResponse response = productService.create(request(5L, null, null, null));

        assertEquals(10L, response.id());
        assertEquals(5L, response.categoryId());
        assertEquals(BigDecimal.ZERO, response.rating());
        assertEquals(0, response.stockQuantity());
        assertEquals(true, response.active());
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void rejectsProductCreationWhenCategoryDoesNotExist() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> productService.create(request(99L, new BigDecimal("9.99"), 1, true)));

        assertEquals(400, exception.getStatusCode().value());
        assertEquals("Category not found.", exception.getReason());
    }

    @Test
    void rejectsDeletingAnUnknownProduct() {
        when(productRepository.existsById(99L)).thenReturn(false);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> productService.delete(99L));

        assertEquals(404, exception.getStatusCode().value());
        assertEquals("Product not found.", exception.getReason());
    }

    private ProductRequest request(Long categoryId, BigDecimal price, Integer stockQuantity, Boolean active) {
        return new ProductRequest(categoryId, UUID.randomUUID(), "Example", "Product", "product",
                "SKU-1", "Description", price, null, stockQuantity, null, null, null, null, null, null,
                null, null, active);
    }
}
