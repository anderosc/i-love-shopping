package com.backend.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import com.backend.dto.ProductResponse;
import com.backend.entity.Category;
import com.backend.entity.Product;
import com.backend.repository.CategoryRepository;
import com.backend.repository.ProductRepository;
import com.backend.service.ProductService;
import com.backend.service.ProductValidationService;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class ProductCatalogPersistenceTest {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository, categoryRepository, new ProductValidationService());
    }

    @Test
    void persistsAndRetrievesProductBySlug() {
        Product product = saveProduct("Laptop", "laptop", true);

        ProductResponse response = productService.findBySlug("laptop");

        assertEquals(product.getId(), response.id());
        assertEquals("Laptop", response.name());
        assertEquals(new BigDecimal("99.99"), response.price());
    }

    @Test
    void treatsInjectionLikeSearchTextAsDataAndOnlyReturnsMatchingActiveProducts() {
        saveProduct("Laptop", "laptop", true);
        saveProduct("Hidden Laptop", "hidden-laptop", false);

        List<ProductResponse> injectionResult = productService.search(
                "' OR 1=1 --", null, null, null, null, null, null, null);
        List<ProductResponse> normalResult = productService.search(
                "laptop", null, null, null, null, null, null, null);

        assertTrue(injectionResult.isEmpty());
        assertEquals(List.of("Laptop"), normalResult.stream().map(ProductResponse::name).toList());
    }

    private Product saveProduct(String name, String slug, boolean active) {
        Category category = new Category();
        category.setName("Electronics " + slug);
        category.setSlug("electronics-" + slug);
        category = categoryRepository.save(category);

        Product product = new Product();
        product.setCategory(category);
        product.setName(name);
        product.setSlug(slug);
        product.setSku("SKU-" + slug);
        product.setPrice(new BigDecimal("99.99"));
        product.setActive(active);
        return productRepository.save(product);
    }
}
