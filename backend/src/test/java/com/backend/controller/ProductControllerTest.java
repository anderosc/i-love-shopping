package com.backend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.backend.dto.ProductResponse;
import com.backend.entity.Category;
import com.backend.entity.Product;
import com.backend.service.ProductService;

class ProductControllerTest {

    @Test
    void passesSearchFiltersAndSortToCatalogService() {
        ProductService productService = mock(ProductService.class);
        ProductController controller = new ProductController(productService);
        List<ProductResponse> expected = List.of();
        when(productService.search("laptop", 4L, "acme", BigDecimal.TEN, BigDecimal.valueOf(1000),
                true, "price", "asc")).thenReturn(expected);

        List<ProductResponse> result = controller.findAll("laptop", 4L, "acme", BigDecimal.TEN,
                BigDecimal.valueOf(1000), true, "price", "asc");

        assertEquals(expected, result);
        verify(productService).search("laptop", 4L, "acme", BigDecimal.TEN, BigDecimal.valueOf(1000),
                true, "price", "asc");
    }

    @Test
    void mapsMetricAndImperialWeightFieldsInProductResponse() {
        Product product = new Product();
        Category category = new Category();
        category.setId(1L);
        product.setCategory(category);
        product.setWeightKg(new BigDecimal("2.5"));
        product.setWeightLb(new BigDecimal("5.51"));

        ProductResponse response = ProductResponse.from(product);

        assertEquals(new BigDecimal("2.5"), response.weightKg());
        assertEquals(new BigDecimal("5.51"), response.weightLb());
    }
}
