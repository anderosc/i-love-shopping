package com.backend.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.ProductRequest;
import com.backend.dto.ProductResponse;
import com.backend.entity.Category;
import com.backend.entity.Product;
import com.backend.repository.CategoryRepository;
import com.backend.repository.ProductRepository;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Expression;

@Service
public class ProductService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductValidationService productValidationService;

    public ProductService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            ProductValidationService productValidationService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.productValidationService = productValidationService;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream().map(ProductResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> search(
            String query,
            Long categoryId,
            String brand,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean inStock,
            String sortBy,
            String sortDirection) {
        String normalizedQuery = query == null || query.isBlank() ? null : query.trim().toLowerCase();
        boolean relevanceSort = "relevance".equalsIgnoreCase(sortBy) && normalizedQuery != null;

        Specification<Product> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Only active products
            predicates.add(cb.isTrue(root.get("active")));

            // Keyword search across name and description
            if (normalizedQuery != null) {
                String searchPattern = "%" + normalizedQuery + "%";
                Predicate nameLike = cb.like(cb.lower(root.get("name")), searchPattern);
                Predicate descLike = cb.like(cb.lower(root.get("description")), searchPattern);
                predicates.add(cb.or(nameLike, descLike));

                if (relevanceSort) {
                    Expression<Integer> nameScore = cb.<Integer>selectCase()
                            .when(cb.equal(cb.lower(root.get("name")), normalizedQuery), 3)
                            .when(nameLike, 2)
                            .otherwise(0);
                    Expression<Integer> descriptionScore = cb.<Integer>selectCase()
                            .when(descLike, 1)
                            .otherwise(0);
                    cq.orderBy(cb.desc(cb.sum(nameScore, descriptionScore)), cb.asc(root.get("name")));
                }
            }

            // Category filter (including sub-categories)
            if (categoryId != null) {
                List<Long> categoryIds = getCategoryAndChildIds(categoryId);
                predicates.add(root.get("category").get("id").in(categoryIds));
            }

            // Brand filter
            if (brand != null && !brand.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("brand")), brand.trim().toLowerCase()));
            }

            // Min price filter
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }

            // Max price filter
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }

            // In-stock filter
            if (Boolean.TRUE.equals(inStock)) {
                predicates.add(cb.greaterThan(root.get("stockQuantity"), 0));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Sort sort = Sort.unsorted();
        Sort.Direction direction = "desc".equalsIgnoreCase(sortDirection) ? Sort.Direction.DESC : Sort.Direction.ASC;

        if ("price".equalsIgnoreCase(sortBy)) {
            sort = Sort.by(direction, "price");
        } else if ("rating".equalsIgnoreCase(sortBy)) {
            sort = Sort.by(Sort.Direction.DESC, "rating");
        } else if ("name".equalsIgnoreCase(sortBy)) {
            sort = Sort.by(direction, "name");
        } else if ("newest".equalsIgnoreCase(sortBy)) {
            sort = Sort.by(Sort.Direction.DESC, "createdAt");
        }

        return productRepository.findAll(spec, sort).stream().map(ProductResponse::from).toList();
    }

    private List<Long> getCategoryAndChildIds(Long parentId) {
        List<Long> ids = new ArrayList<>();
        ids.add(parentId);
        List<Category> children = categoryRepository.findByParentId(parentId);
        for (Category child : children) {
            ids.addAll(getCategoryAndChildIds(child.getId()));
        }
        return ids;
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return productRepository.findById(id)
                .map(ProductResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found."));
    }

    @Transactional(readOnly = true)
    public ProductResponse findBySlug(String slug) {
        return productRepository.findBySlug(slug)
                .map(ProductResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found."));
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        productValidationService.validate(request);
        Product product = new Product();
        applyRequest(product, request);
        return ProductResponse.from(productRepository.save(product));
        }

        @Transactional
        public ProductResponse update(Long id, ProductRequest request) {
        productValidationService.validate(request);
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found."));
        applyRequest(product, request);
        return ProductResponse.from(productRepository.save(product));
        }

        private void applyRequest(Product product, ProductRequest request) {
        product.setCategory(categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category not found.")));
        product.setBrandId(request.brandId());
        product.setBrand(request.brand());
        product.setName(request.name());
        product.setSlug(request.slug());
        product.setSku(request.sku());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setRating(request.rating() == null ? BigDecimal.ZERO : request.rating());
        product.setStockQuantity(request.stockQuantity() == null ? 0 : request.stockQuantity());
        product.setWeightKg(request.weightKg());
        product.setWeightLb(request.weightLb());
        product.setLengthCm(request.lengthCm());
        product.setWidthCm(request.widthCm());
        product.setHeightCm(request.heightCm());
        product.setLengthIn(request.lengthIn());
        product.setWidthIn(request.widthIn());
        product.setHeightIn(request.heightIn());
        product.setActive(request.active() == null || request.active());
    }

    @Transactional
    public void delete(Long id) {
        if (!productRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found.");
        }
        productRepository.deleteById(id);
    }
}
