package com.backend.service;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.AttributeOptionRequest;
import com.backend.dto.AttributeRequest;
import com.backend.dto.AttributeResponse;
import com.backend.entity.Attribute;
import com.backend.entity.AttributeOption;
import com.backend.repository.AttributeRepository;

@Service
public class AttributeService {
    private final AttributeRepository attributeRepository;

    public AttributeService(AttributeRepository attributeRepository) {
        this.attributeRepository = attributeRepository;
    }

    @Transactional(readOnly = true)
    public List<AttributeResponse> findAll() {
        return attributeRepository.findAll().stream().map(AttributeResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public AttributeResponse findById(UUID id) {
        return attributeRepository.findById(id)
                .map(AttributeResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Attribute not found."));
    }

    @Transactional(readOnly = true)
    public AttributeResponse findBySlug(String slug) {
        return attributeRepository.findBySlug(slug)
                .map(AttributeResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Attribute not found."));
    }

    @Transactional
    public AttributeResponse create(AttributeRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Attribute name is required.");
        }
        if (request.slug() == null || request.slug().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Attribute slug is required.");
        }
        if (request.type() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Attribute type is required.");
        }
        if (attributeRepository.findBySlug(request.slug()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Attribute slug already exists.");
        }

        Attribute attribute = new Attribute();
        attribute.setName(request.name());
        attribute.setSlug(request.slug());
        attribute.setType(request.type());
        attribute.setUnit(request.unit());
        attribute.setFilterable(request.filterable() != null && request.filterable());
        attribute.setRequired(request.required() != null && request.required());

        if (request.options() != null) {
            for (AttributeOptionRequest optReq : request.options()) {
                AttributeOption option = new AttributeOption();
                option.setAttribute(attribute);
                option.setValue(optReq.value());
                option.setSlug(optReq.slug());
                option.setSortOrder(optReq.sortOrder() == null ? 0 : optReq.sortOrder());
                attribute.getOptions().add(option);
            }
        }

        return AttributeResponse.from(attributeRepository.save(attribute));
    }

    @Transactional
    public AttributeResponse update(UUID id, AttributeRequest request) {
        Attribute attribute = attributeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Attribute not found."));

        if (request.name() != null && !request.name().isBlank()) {
            attribute.setName(request.name());
        }
        if (request.slug() != null && !request.slug().isBlank() && !request.slug().equals(attribute.getSlug())) {
            if (attributeRepository.findBySlug(request.slug()).isPresent()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Attribute slug already exists.");
            }
            attribute.setSlug(request.slug());
        }
        if (request.type() != null) {
            attribute.setType(request.type());
        }
        if (request.unit() != null) {
            attribute.setUnit(request.unit());
        }
        if (request.filterable() != null) {
            attribute.setFilterable(request.filterable());
        }
        if (request.required() != null) {
            attribute.setRequired(request.required());
        }

        if (request.options() != null) {
            attribute.getOptions().clear();
            for (AttributeOptionRequest optReq : request.options()) {
                AttributeOption option = new AttributeOption();
                option.setAttribute(attribute);
                option.setValue(optReq.value());
                option.setSlug(optReq.slug());
                option.setSortOrder(optReq.sortOrder() == null ? 0 : optReq.sortOrder());
                attribute.getOptions().add(option);
            }
        }

        return AttributeResponse.from(attributeRepository.save(attribute));
    }

    @Transactional
    public void delete(UUID id) {
        if (!attributeRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Attribute not found.");
        }
        attributeRepository.deleteById(id);
    }
}
