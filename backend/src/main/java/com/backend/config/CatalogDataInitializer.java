package com.backend.config;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.backend.entity.Category;
import com.backend.entity.Brand;
import com.backend.entity.Product;
import com.backend.entity.ProductImage;
import com.backend.repository.BrandRepository;
import com.backend.repository.CategoryRepository;
import com.backend.repository.ProductImageRepository;
import com.backend.repository.ProductRepository;

@Component
public class CatalogDataInitializer implements CommandLineRunner {
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;

    public CatalogDataInitializer(
            CategoryRepository categoryRepository,
            BrandRepository brandRepository,
            ProductRepository productRepository,
            ProductImageRepository productImageRepository) {
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.productRepository = productRepository;
        this.productImageRepository = productImageRepository;
    }

    record CategoryDefinition(String parentName, List<String> subCategories) {}

    @Override
    @Transactional
    public void run(String... args) {
        Map<String, Brand> brands = ensureBrands();

        if (categoryRepository.count() > 0 && productRepository.count() > 0) {
            synchronizeExistingProducts(brands);
            return;
        }

        if (categoryRepository.count() > 0 && productRepository.count() == 0) {
            seedProductsForExistingCategories(brands);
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
                    String brandName = brandNameFor(def.parentName(), productNumber);
                    product.setBrand(brands.get(brandName).getName());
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

    private void seedProductsForExistingCategories(Map<String, Brand> brands) {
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
                String brandName = brandNameFor(category.getName(), productNumber);

                Brand brand = brands.get(brandName);
                if (brand != null) {
                    product.setBrand(brand.getName());
                } else {
                    product.setBrand("Generic");
                }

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

    private Map<String, Brand> ensureBrands() {
        Map<String, Brand> brands = new HashMap<>();
        for (String brandName : List.of("Apple", "Samsung", "Generic")) {
            brands.put(brandName, ensureBrand(brandName));
        }
        return brands;
    }

    private void synchronizeExistingProducts(Map<String, Brand> brands) {
        for (Product product : productRepository.findAll()) {
            String brandName = product.getBrand();
            if (brandName == null || brandName.isBlank()) {
                brandName = "Generic";
                product.setBrand(brands.get(brandName).getName());
                productRepository.save(product);
            } else {
                ensureBrand(brandName);
            }
        }
    }

    private Brand ensureBrand(String brandName) {
        return brandRepository.findByName(brandName).orElseGet(() -> {
            Brand newBrand = new Brand();
            newBrand.setName(brandName);
            newBrand.setSlug(slugify(brandName));
            newBrand.setDescription("Products by " + brandName + ".");
            return brandRepository.save(newBrand);
        });
    }

    private String brandNameFor(String categoryName, int productNumber) {
        if (categoryName == null) {
            return "Generic";
        }

        String normalized = categoryName.trim();
        boolean isElectronicsCategory = normalized.equalsIgnoreCase("Electronics")
                || normalized.equalsIgnoreCase("Smartphones")
                || normalized.equalsIgnoreCase("Laptops")
                || normalized.equalsIgnoreCase("Audio and Headphones");

        if (!isElectronicsCategory) {
            return "Generic";
        }

        return productNumber == 2 ? "Samsung" : "Apple";
    }

    private BigDecimal toInches(BigDecimal cmValue) {
        return cmValue.divide(BigDecimal.valueOf(2.54), 2, RoundingMode.HALF_UP);
    }

    private String slugify(String value) {
        return value.toLowerCase().replace(" ", "-");
    }
}
