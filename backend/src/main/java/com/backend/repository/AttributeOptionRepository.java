package com.backend.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.backend.entity.AttributeOption;

public interface AttributeOptionRepository extends JpaRepository<AttributeOption, UUID> {
    List<AttributeOption> findAllByAttributeIdOrderBySortOrderAsc(UUID attributeId);

    Optional<AttributeOption> findByAttributeIdAndSlug(UUID attributeId, String slug);
}
