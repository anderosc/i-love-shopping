package com.backend.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.ProductImageResponse;
import com.backend.entity.ProductImage;
import com.backend.repository.ProductImageRepository;
import com.backend.repository.ProductRepository;

@Service
public class ProductImageService {
    private final ProductImageRepository imageRepository;
    private final ProductRepository productRepository;
    private final Path uploadDirectory;

    public ProductImageService(
            ProductImageRepository imageRepository,
            ProductRepository productRepository,
            @Value("${app.upload-dir:uploads/product-images}") String uploadDirectory) {
        this.imageRepository = imageRepository;
        this.productRepository = productRepository;
        this.uploadDirectory = Paths.get(uploadDirectory).toAbsolutePath().normalize();
    }

    @Transactional(readOnly = true)
    public List<ProductImageResponse> findAll(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found.");
        }
        return imageRepository.findAllByProductIdOrderBySortOrderAsc(productId)
                .stream().map(ProductImageResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductImageResponse> findAll() {
        return imageRepository.findAllByOrderBySortOrderAsc()
                .stream().map(ProductImageResponse::from).toList();
    }

    @Transactional
    public ProductImageResponse create(
            Long productId,
            MultipartFile imageFile,
            String altText,
            Integer sortOrder,
            Boolean primaryImage) {
        if (imageFile == null || imageFile.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An image file is required.");
        }
        
        String contentType = imageFile.getContentType();
        String originalFilename = imageFile.getOriginalFilename();
        boolean isImageContentType = contentType != null && contentType.startsWith("image/");
        boolean hasImageExtension = originalFilename != null && originalFilename.toLowerCase().matches(".*\\.(jpg|jpeg|png|gif|webp|svg)$");

        if (!isImageContentType && !hasImageExtension) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only image files are supported.");
        }

        ProductImage image = new ProductImage();
        image.setProduct(productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product with ID " + productId + " not found.")));

        String filename = UUID.randomUUID() + extension(imageFile.getOriginalFilename());
        try {
            Files.createDirectories(uploadDirectory);
            imageFile.transferTo(uploadDirectory.resolve(filename));
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save image file.", exception);
        }

        image.setImageUrl("/api/product-images/files/" + filename);
        image.setAltText(altText);
        image.setSortOrder(sortOrder == null ? 0 : sortOrder);
        image.setPrimaryImage(primaryImage != null && primaryImage);
        try {
            return ProductImageResponse.from(imageRepository.save(image));
        } catch (RuntimeException exception) {
            deleteFile(filename);
            throw exception;
        }
    }

    @Transactional
    public void delete(Long id) {
        ProductImage image = imageRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product image not found."));
        imageRepository.delete(image);
        String prefix = "/api/product-images/files/";
        if (image.getImageUrl() != null && image.getImageUrl().startsWith(prefix)) {
            deleteFile(image.getImageUrl().substring(prefix.length()));
        }
    }

    public Path resolveFile(String filename) {
        Path file = uploadDirectory.resolve(filename).normalize();
        if (!file.getParent().equals(uploadDirectory)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid image path.");
        }
        return file;
    }

    private String extension(String originalFilename) {
        if (originalFilename == null) {
            return "";
        }
        String filename = Paths.get(originalFilename).getFileName().toString();
        int dot = filename.lastIndexOf('.');
        if (dot < 0) {
            return "";
        }
        String extension = filename.substring(dot).toLowerCase();
        return extension.matches("\\.(jpg|jpeg|png|gif|webp|svg)") ? extension : "";
    }

    private void deleteFile(String filename) {
        try {
            Files.deleteIfExists(resolveFile(filename));
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not delete image file.", exception);
        }
    }
}
