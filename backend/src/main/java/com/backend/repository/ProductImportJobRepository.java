package com.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.backend.entity.ProductImportJob;

public interface ProductImportJobRepository extends JpaRepository<ProductImportJob, Long> {
    List<ProductImportJob> findAllByOrderByCreatedAtDesc();
}