package com.backend.config;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.backend.entity.Category;
import com.backend.entity.Product;
import com.backend.entity.ProductImage;
import com.backend.repository.CategoryRepository;
import com.backend.repository.ProductImageRepository;
import com.backend.repository.ProductRepository;

@Component
public class CatalogDataInitializer implements CommandLineRunner {
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;

    public CatalogDataInitializer(
            CategoryRepository categoryRepository,
            ProductRepository productRepository,
            ProductImageRepository productImageRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.productImageRepository = productImageRepository;
    }

    record CategoryDefinition(String parentName, List<String> subCategories) {}

    @Override
    @Transactional
    public void run(String... args) {
        if (categoryRepository.count() > 0 || productRepository.count() > 0) {
            return;
        }

        List<CategoryDefinition> categoryDefinitions = List.of(
                new CategoryDefinition("Electronics", List.of("Smartphones", "Laptops", "Audio and Headphones")),
                new CategoryDefinition("Fashion", List.of("Men's Clothing", "Women's Clothing", "Footwear")),
                new CategoryDefinition("Home and Kitchen", List.of("Cookware", "Kitchen Appliances", "Furniture")),
                new CategoryDefinition("Sports and Outdoors", List.of("Fitness and Exercise", "Camping and Hiking")),
                new CategoryDefinition("Books", List.of("Fiction", "Non-Fiction", "Sci-Fi and Fantasy"))
        );

        for (CategoryDefinition def : categoryDefinitions) {
            Category parentCategory = new Category();
            String parentSlug = slugify(def.parentName());
            parentCategory.setName(def.parentName());
            parentCategory.setSlug(parentSlug);
            parentCategory.setDescription("Products in the " + def.parentName() + " category.");
            parentCategory.setActive(true);
            Category savedParent = categoryRepository.save(parentCategory);

            for (String subName : def.subCategories()) {
                Category subCategory = new Category();
                String subSlug = slugify(subName);
                subCategory.setParent(savedParent);
                subCategory.setName(subName);
                subCategory.setSlug(subSlug);
                subCategory.setDescription("Products in " + subName + " under " + def.parentName() + ".");
                subCategory.setActive(true);
                Category savedSubCategory = categoryRepository.save(subCategory);

                for (int productNumber = 1; productNumber <= 3; productNumber++) {
                    Product product = new Product();
                    product.setCategory(savedSubCategory);
                    product.setName(subName + " Product " + productNumber);
                    product.setSlug(subSlug + "-product-" + productNumber);
                    product.setSku(subSlug.toUpperCase().replace('-', '_') + "-" + productNumber);
                    product.setBrand(def.parentName().equals("Electronics") ? "Apple" : "Generic");
                    product.setDescription("Sample high quality " + subName.toLowerCase() + " item.");
                    product.setPrice(BigDecimal.valueOf(1999L + productNumber * 1250L, 2));
                    product.setRating(BigDecimal.valueOf(3.5 + (productNumber * 0.4)));
                    product.setStockQuantity(25);
                    product.setActive(true);
                    Product savedProduct = productRepository.save(product);

                    ProductImage image = new ProductImage();
                    image.setProduct(savedProduct);
                    image.setImageUrl("https://picsum.photos/seed/" + product.getSlug() + "/600/600");
                    image.setAltText(product.getName());
                    image.setSortOrder(0);
                    image.setPrimaryImage(true);
                    productImageRepository.save(image);
                }
            }
        }
    }

    private String slugify(String value) {
        return value.toLowerCase().replace(" ", "-");
    }
}
