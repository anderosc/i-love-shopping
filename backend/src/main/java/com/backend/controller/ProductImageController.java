package com.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.backend.dto.ProductImageResponse;
import com.backend.service.ProductImageService;

@RestController
@RequestMapping("/api/product-images")
public class ProductImageController {
    private final ProductImageService imageService;

    public ProductImageController(ProductImageService imageService) {
        this.imageService = imageService;
    }

    @GetMapping
    public List<ProductImageResponse> findAll() {
        return imageService.findAll();
    }

    @GetMapping("/product/{productId}")
    public List<ProductImageResponse> findByProduct(@PathVariable Long productId) {
        return imageService.findAll(productId);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@adminAccessChecker.isAdminWithTwoFactor(authentication)")
    public ProductImageResponse create(
            @RequestParam("productId") Long productId,
            @RequestParam("image") MultipartFile image,
            @RequestParam(value = "altText", required = false) String altText,
            @RequestParam(value = "sortOrder", required = false) Integer sortOrder,
            @RequestParam(value = "primaryImage", required = false) Boolean primaryImage) {
        return imageService.create(productId, image, altText, sortOrder, primaryImage);
    }

    @GetMapping("/files/{filename}")
    public ResponseEntity<Resource> getFile(@PathVariable String filename) {
        java.nio.file.Path file = imageService.resolveFile(filename);
        FileSystemResource resource = new FileSystemResource(file);
        if (!resource.exists() || !resource.isReadable()) {
            return ResponseEntity.notFound().build();
        }

        MediaType mediaType = MediaTypeFactory.getMediaType(file.getFileName().toString())
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok().contentType(mediaType).body(resource);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@adminAccessChecker.isAdminWithTwoFactor(authentication)")
    public void delete(@PathVariable Long id) {
        imageService.delete(id);
    }
}
