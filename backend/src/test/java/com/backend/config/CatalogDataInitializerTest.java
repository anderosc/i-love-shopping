package com.backend.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.backend.entity.Category;
import com.backend.entity.Product;
import com.backend.repository.CategoryRepository;
import com.backend.repository.DeliveryOptionRepository;
import com.backend.repository.ProductImageRepository;
import com.backend.repository.ProductRepository;

class CatalogDataInitializerTest {

    @Test
    void seedsProductsWhenCategoriesExistButProductTableIsEmpty() {
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        ProductRepository productRepository = mock(ProductRepository.class);
        ProductImageRepository productImageRepository = mock(ProductImageRepository.class);
        DeliveryOptionRepository deliveryOptionRepository = mock(DeliveryOptionRepository.class);

        CatalogDataInitializer initializer = new CatalogDataInitializer(
                categoryRepository,
                productRepository,
                productImageRepository,
                deliveryOptionRepository);

        Category mainCategory = new Category();
        mainCategory.setId(1L);
        mainCategory.setName("Electronics");

        Category subCategory = new Category();
        subCategory.setId(2L);
        subCategory.setName("Smartphones");
        subCategory.setParent(mainCategory);

        when(categoryRepository.count()).thenReturn(2L);
        when(productRepository.count()).thenReturn(0L);
        when(categoryRepository.findAll()).thenReturn(List.of(mainCategory, subCategory));
        when(categoryRepository.findByParentId(1L)).thenReturn(List.of(subCategory));
        when(categoryRepository.findByParentId(2L)).thenReturn(List.of());
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category savedCategory = invocation.getArgument(0);
            savedCategory.setId(1L);
            return savedCategory;
        });
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        initializer.run();

        verify(productRepository, org.mockito.Mockito.atLeastOnce()).save(any(Product.class));
        verify(productImageRepository, org.mockito.Mockito.atLeastOnce()).save(any());
    }
}
