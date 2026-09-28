package com.backend.config;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.backend.entity.Category;
import com.backend.entity.Product;
import com.backend.entity.ProductImage;
import com.backend.entity.DeliveryOption;
import com.backend.repository.CategoryRepository;
import com.backend.repository.DeliveryOptionRepository;
import com.backend.repository.ProductImageRepository;
import com.backend.repository.ProductRepository;

@Component
public class CatalogDataInitializer implements CommandLineRunner {
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final DeliveryOptionRepository deliveryOptionRepository;

    public CatalogDataInitializer(
            CategoryRepository categoryRepository,
            ProductRepository productRepository,
            ProductImageRepository productImageRepository,
            DeliveryOptionRepository deliveryOptionRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.productImageRepository = productImageRepository;
        this.deliveryOptionRepository = deliveryOptionRepository;
    }

    record CategoryDefinition(String parentName, List<String> subCategories) {}

    @Override
    @Transactional
    public void run(String... args) {
        ensureDeliveryOptions();

        if (categoryRepository.count() > 0 && productRepository.count() > 0) {
            return;
        }

        if (categoryRepository.count() > 0 && productRepository.count() == 0) {
            seedProductsForExistingCategories();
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
                    product.setDescription("Sample high quality " + subName.toLowerCase() + " item.");
                    product.setPrice(BigDecimal.valueOf(1999L + productNumber * 1250L, 2));
                    product.setRating(BigDecimal.valueOf(3.5 + (productNumber * 0.4)));
                    product.setStockQuantity(25);

                    BigDecimal weightKg = BigDecimal.valueOf(0.45 + productNumber * 0.35).setScale(2, RoundingMode.HALF_UP);
                    product.setWeightKg(weightKg);
                    product.setWeightLb(weightKg.multiply(BigDecimal.valueOf(2.20462)).setScale(2, RoundingMode.HALF_UP));

                    BigDecimal lengthCm = BigDecimal.valueOf(10 + productNumber * 4);
                    BigDecimal widthCm = BigDecimal.valueOf(6 + productNumber * 2);
                    BigDecimal heightCm = BigDecimal.valueOf(2 + productNumber);
                    product.setLengthCm(lengthCm);
                    product.setWidthCm(widthCm);
                    product.setHeightCm(heightCm);
                    product.setLengthIn(toInches(lengthCm));
                    product.setWidthIn(toInches(widthCm));
                    product.setHeightIn(toInches(heightCm));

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

    private void seedProductsForExistingCategories() {
        List<Category> categories = categoryRepository.findAll();
        for (Category category : categories) {
            if (!categoryRepository.findByParentId(category.getId()).isEmpty()) {
                continue;
            }

            for (int productNumber = 1; productNumber <= 3; productNumber++) {
                Product product = new Product();
                product.setCategory(category);
                product.setName(category.getName() + " Product " + productNumber);
                product.setSlug(slugify(category.getName()) + "-product-" + productNumber);
                product.setSku(category.getName().toUpperCase().replace(' ', '_') + "-" + productNumber);

                product.setDescription("Sample high quality " + category.getName().toLowerCase() + " item.");
                product.setPrice(BigDecimal.valueOf(1999L + productNumber * 1250L, 2));
                product.setRating(BigDecimal.valueOf(3.5 + (productNumber * 0.4)));
                product.setStockQuantity(25);

                BigDecimal weightKg = BigDecimal.valueOf(0.45 + productNumber * 0.35).setScale(2, java.math.RoundingMode.HALF_UP);
                product.setWeightKg(weightKg);
                product.setWeightLb(weightKg.multiply(BigDecimal.valueOf(2.20462)).setScale(2, java.math.RoundingMode.HALF_UP));

                BigDecimal lengthCm = BigDecimal.valueOf(10 + productNumber * 4);
                BigDecimal widthCm = BigDecimal.valueOf(6 + productNumber * 2);
                BigDecimal heightCm = BigDecimal.valueOf(2 + productNumber);
                product.setLengthCm(lengthCm);
                product.setWidthCm(widthCm);
                product.setHeightCm(heightCm);
                product.setLengthIn(toInches(lengthCm));
                product.setWidthIn(toInches(widthCm));
                product.setHeightIn(toInches(heightCm));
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

    private void ensureDeliveryOptions() {
        if (!deliveryOptionRepository.findByActiveTrueOrderByNameAsc().isEmpty()) {
            return;
        }

        List<DeliveryOption> existingOptions = deliveryOptionRepository.findAllByOrderByActiveDescNameAsc();
        if (!existingOptions.isEmpty()) {
            DeliveryOption fallbackOption = existingOptions.get(0);
            fallbackOption.setActive(true);
            if (fallbackOption.getPrice() == null) {
                fallbackOption.setPrice(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            }
            if (fallbackOption.getEstimatedDaysMin() == null) {
                fallbackOption.setEstimatedDaysMin(1);
            }
            if (fallbackOption.getEstimatedDaysMax() == null || fallbackOption.getEstimatedDaysMax() < fallbackOption.getEstimatedDaysMin()) {
                fallbackOption.setEstimatedDaysMax(fallbackOption.getEstimatedDaysMin());
            }
            deliveryOptionRepository.save(fallbackOption);
            return;
        }

        deliveryOptionRepository.save(defaultDeliveryOption(
                "Standard Delivery",
                "Delivered within 3-5 business days.",
                BigDecimal.valueOf(4.99),
                3,
                5));
        deliveryOptionRepository.save(defaultDeliveryOption(
                "Express Delivery",
                "Delivered within 1-2 business days.",
                BigDecimal.valueOf(9.99),
                1,
                2));
    }

    private DeliveryOption defaultDeliveryOption(
            String name,
            String description,
            BigDecimal price,
            int estimatedDaysMin,
            int estimatedDaysMax) {
        DeliveryOption option = new DeliveryOption();
        option.setName(name);
        option.setDescription(description);
        option.setPrice(price.setScale(2, RoundingMode.HALF_UP));
        option.setEstimatedDaysMin(estimatedDaysMin);
        option.setEstimatedDaysMax(estimatedDaysMax);
        option.setActive(true);
        return option;
    }

    private BigDecimal toInches(BigDecimal cmValue) {
        return cmValue.divide(BigDecimal.valueOf(2.54), 2, RoundingMode.HALF_UP);
    }

    private String slugify(String value) {
        return value.toLowerCase().replace(" ", "-");
    }
}
