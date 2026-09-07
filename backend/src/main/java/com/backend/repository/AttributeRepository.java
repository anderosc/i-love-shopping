package com.backend.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.backend.entity.Attribute;

public interface AttributeRepository extends JpaRepository<Attribute, UUID> {
    Optional<Attribute> findBySlug(String slug);
}
