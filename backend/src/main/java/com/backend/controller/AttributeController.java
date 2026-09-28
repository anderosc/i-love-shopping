package com.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.dto.AttributeRequest;
import com.backend.dto.AttributeResponse;
import com.backend.service.AttributeService;

@RestController
@RequestMapping("/api/attributes")
public class AttributeController {
    private final AttributeService attributeService;

    public AttributeController(AttributeService attributeService) {
        this.attributeService = attributeService;
    }

    @GetMapping
    public List<AttributeResponse> findAll() {
        return attributeService.findAll();
    }

    @GetMapping("/{id}")
    public AttributeResponse findById(@PathVariable UUID id) {
        return attributeService.findById(id);
    }

    @GetMapping("/slug/{slug}")
    public AttributeResponse findBySlug(@PathVariable String slug) {
        return attributeService.findBySlug(slug);
    }

    @PostMapping
    @PreAuthorize("@adminAccessChecker.isAdminWithTwoFactor(authentication)")
    public AttributeResponse create(@RequestBody AttributeRequest request) {
        return attributeService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@adminAccessChecker.isAdminWithTwoFactor(authentication)")
    public AttributeResponse update(@PathVariable UUID id, @RequestBody AttributeRequest request) {
        return attributeService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@adminAccessChecker.isAdminWithTwoFactor(authentication)")
    public void delete(@PathVariable UUID id) {
        attributeService.delete(id);
    }
}
