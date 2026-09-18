package com.backend.service;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.imageio.ImageIO;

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
    private static final int THUMBNAIL_SIZE = 160;
    private static final int MEDIUM_SIZE = 640;
    private static final int LARGE_SIZE = 1440;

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

        String extension = extension(imageFile.getOriginalFilename());
        String basename = UUID.randomUUID().toString();
        String filename = basename + "-full" + extension;
        List<String> writtenFiles = new ArrayList<>();
        try {
            Files.createDirectories(uploadDirectory);

            byte[] bytes = imageFile.getBytes();
            writeBytesFile(filename, bytes);
            writtenFiles.add(filename);

            VariantUrls variantUrls = createVariants(bytes, basename, extension, contentType);
            writtenFiles.addAll(variantUrls.filenames());

            image.setImageUrl(toApiUrl(filename));
            image.setThumbnailUrl(variantUrls.thumbnailUrl() == null ? toApiUrl(filename) : variantUrls.thumbnailUrl());
            image.setMediumUrl(variantUrls.mediumUrl() == null ? toApiUrl(filename) : variantUrls.mediumUrl());
            image.setLargeUrl(variantUrls.largeUrl() == null ? toApiUrl(filename) : variantUrls.largeUrl());
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save image file.", exception);
        }

        image.setAltText(altText);
        image.setSortOrder(sortOrder == null ? 0 : sortOrder);
        image.setPrimaryImage(primaryImage != null && primaryImage);
        try {
            return ProductImageResponse.from(imageRepository.save(image));
        } catch (RuntimeException exception) {
            writtenFiles.forEach(this::deleteFileQuietly);
            throw exception;
        }
    }

    @Transactional
    public void delete(Long id) {
        ProductImage image = imageRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product image not found."));
        imageRepository.delete(image);
        deleteIfManaged(image.getImageUrl());
        deleteIfManaged(image.getThumbnailUrl());
        deleteIfManaged(image.getMediumUrl());
        deleteIfManaged(image.getLargeUrl());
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

    private void writeBytesFile(String filename, byte[] bytes) throws IOException {
        Files.write(uploadDirectory.resolve(filename), bytes);
    }

    private VariantUrls createVariants(byte[] bytes, String basename, String extension, String contentType) throws IOException {
        if (!supportsResizing(extension, contentType)) {
            return VariantUrls.empty();
        }

        try (InputStream inputStream = new ByteArrayInputStream(bytes)) {
            BufferedImage original = ImageIO.read(inputStream);
            if (original == null) {
                return VariantUrls.empty();
            }

            String formatName = imageFormat(extension);
            String thumbnailFilename = basename + "-thumb" + extension;
            String mediumFilename = basename + "-medium" + extension;
            String largeFilename = basename + "-large" + extension;

            writeResizedImage(thumbnailFilename, resize(original, THUMBNAIL_SIZE));
            writeResizedImage(mediumFilename, resize(original, MEDIUM_SIZE));
            writeResizedImage(largeFilename, resize(original, LARGE_SIZE));

            return new VariantUrls(
                    toApiUrl(thumbnailFilename),
                    toApiUrl(mediumFilename),
                    toApiUrl(largeFilename),
                    List.of(thumbnailFilename, mediumFilename, largeFilename),
                    formatName);
        }
    }

    private void writeResizedImage(String filename, BufferedImage image) throws IOException {
        String formatName = imageFormat(filename.substring(filename.lastIndexOf('.')));
        if (!ImageIO.write(image, formatName, uploadDirectory.resolve(filename).toFile())) {
            throw new IOException("Unsupported image format for resized file: " + filename);
        }
    }

    private BufferedImage resize(BufferedImage source, int maxDimension) {
        int sourceWidth = source.getWidth();
        int sourceHeight = source.getHeight();
        if (sourceWidth <= maxDimension && sourceHeight <= maxDimension) {
            return source;
        }

        double scale = Math.min((double) maxDimension / sourceWidth, (double) maxDimension / sourceHeight);
        int targetWidth = Math.max(1, (int) Math.round(sourceWidth * scale));
        int targetHeight = Math.max(1, (int) Math.round(sourceHeight * scale));
        int imageType = source.getType() == BufferedImage.TYPE_CUSTOM ? BufferedImage.TYPE_INT_ARGB : source.getType();

        BufferedImage resized = new BufferedImage(targetWidth, targetHeight, imageType);
        Graphics2D graphics = resized.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.drawImage(source, 0, 0, targetWidth, targetHeight, null);
        } finally {
            graphics.dispose();
        }
        return resized;
    }

    private boolean supportsResizing(String extension, String contentType) {
        String normalized = extension == null ? "" : extension.toLowerCase();
        if (".svg".equals(normalized) || ".webp".equals(normalized)) {
            return false;
        }
        return contentType == null || contentType.startsWith("image/");
    }

    private String imageFormat(String extension) {
        return switch (extension.toLowerCase()) {
            case ".jpeg", ".jpg" -> "jpg";
            case ".png" -> "png";
            case ".gif" -> "gif";
            case ".bmp" -> "bmp";
            default -> "png";
        };
    }

    private String toApiUrl(String filename) {
        return "/api/product-images/files/" + filename;
    }

    private void deleteIfManaged(String imageUrl) {
        String prefix = "/api/product-images/files/";
        if (imageUrl != null && imageUrl.startsWith(prefix)) {
            deleteFile(imageUrl.substring(prefix.length()));
        }
    }

    private void deleteFileQuietly(String filename) {
        try {
            Files.deleteIfExists(resolveFile(filename));
        } catch (IOException ignored) {
        }
    }

    private record VariantUrls(
            String thumbnailUrl,
            String mediumUrl,
            String largeUrl,
            List<String> filenames,
            String formatName) {
        private static VariantUrls empty() {
            return new VariantUrls(null, null, null, List.of(), null);
        }
    }
}
