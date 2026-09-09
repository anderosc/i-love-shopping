package com.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.backend.entity.ProductImage;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {
    List<ProductImage> findAllByOrderBySortOrderAsc();

    List<ProductImage> findAllByProductIdOrderBySortOrderAsc(Long productId);

    Optional<ProductImage> findFirstByProductIdOrderByPrimaryImageDescSortOrderAsc(Long productId);
}
