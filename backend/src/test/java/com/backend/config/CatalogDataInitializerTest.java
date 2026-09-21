package com.backend.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.backend.entity.Brand;
import com.backend.entity.Category;
import com.backend.entity.Product;
import com.backend.repository.BrandRepository;
import com.backend.repository.CategoryRepository;
import com.backend.repository.DeliveryOptionRepository;
import com.backend.repository.ProductImageRepository;
import com.backend.repository.ProductRepository;

class CatalogDataInitializerTest {

    @Test
    void seedsProductsWhenCategoriesExistButProductTableIsEmpty() {
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        BrandRepository brandRepository = mock(BrandRepository.class);
        ProductRepository productRepository = mock(ProductRepository.class);
        ProductImageRepository productImageRepository = mock(ProductImageRepository.class);
        DeliveryOptionRepository deliveryOptionRepository = mock(DeliveryOptionRepository.class);

        CatalogDataInitializer initializer = new CatalogDataInitializer(
                categoryRepository,
                brandRepository,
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
        when(brandRepository.findByName("Apple")).thenReturn(java.util.Optional.of(new Brand()));
        when(brandRepository.findByName("Samsung")).thenReturn(java.util.Optional.of(new Brand()));
        when(brandRepository.findByName("Generic")).thenReturn(java.util.Optional.of(new Brand()));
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

        @Test
        void assignsAppleAndSamsungToElectronicsSubcategories() throws Exception {
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        BrandRepository brandRepository = mock(BrandRepository.class);
        ProductRepository productRepository = mock(ProductRepository.class);
        ProductImageRepository productImageRepository = mock(ProductImageRepository.class);
        DeliveryOptionRepository deliveryOptionRepository = mock(DeliveryOptionRepository.class);

        CatalogDataInitializer initializer = new CatalogDataInitializer(
            categoryRepository,
            brandRepository,
            productRepository,
            productImageRepository,
            deliveryOptionRepository);

        when(brandRepository.findByName("Apple")).thenReturn(java.util.Optional.of(new Brand()));
        when(brandRepository.findByName("Samsung")).thenReturn(java.util.Optional.of(new Brand()));
        when(brandRepository.findByName("Generic")).thenReturn(java.util.Optional.of(new Brand()));

        var method = CatalogDataInitializer.class.getDeclaredMethod("brandNameFor", String.class, int.class);
        method.setAccessible(true);

        org.junit.jupiter.api.Assertions.assertEquals("Apple", method.invoke(initializer, "Smartphones", 1));
        org.junit.jupiter.api.Assertions.assertEquals("Samsung", method.invoke(initializer, "Smartphones", 2));
        org.junit.jupiter.api.Assertions.assertEquals("Generic", method.invoke(initializer, "Fashion", 1));
        }
}
