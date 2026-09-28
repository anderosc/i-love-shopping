package com.backend.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.backend.dto.ProductImportJobResponse;
import com.backend.dto.ProductRequest;
import com.backend.entity.ImportStatus;
import com.backend.entity.ProductImportJob;
import com.backend.entity.User;
import com.backend.repository.ProductImportJobRepository;

@Service
public class ProductImportService {
    private final ProductImportJobRepository productImportJobRepository;
    private final ProductService productService;

    public ProductImportService(
            ProductImportJobRepository productImportJobRepository,
            ProductService productService) {
        this.productImportJobRepository = productImportJobRepository;
        this.productService = productService;
    }

    public ProductImportJobResponse importProducts(MultipartFile file, User uploadedBy) {
        if (uploadedBy == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Admin user could not be resolved.");
        }
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A product import file is required.");
        }

        String filename = file.getOriginalFilename() == null ? "products.csv" : file.getOriginalFilename();
        String lowerName = filename.toLowerCase(Locale.ROOT);
        if (lowerName.endsWith(".csv")) {
            return importCsv(file, uploadedBy, filename);
        }
        if (lowerName.endsWith(".json")) {
            return importJson(file, uploadedBy, filename);
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only CSV or JSON product imports are supported.");
    }

    public ProductImportJobResponse importCsv(MultipartFile file, User uploadedBy) {
        return importCsv(file, uploadedBy, file.getOriginalFilename() == null ? "products.csv" : file.getOriginalFilename());
    }

    private ProductImportJobResponse importCsv(MultipartFile file, User uploadedBy, String filename) {
        ProductImportJob job = new ProductImportJob();
        job.setUploadedBy(uploadedBy);
        job.setFilename(filename);
        job.setFormat("csv");
        job.setStatus(ImportStatus.PROCESSING);
        job.setStartedAt(LocalDateTime.now());
        productImportJobRepository.save(job);

        List<String> errors = new ArrayList<>();
        int successfulRows = 0;
        int failedRows = 0;
        int totalRows = 0;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null || headerLine.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The CSV file is empty.");
            }

            String[] headers = splitCsvLine(headerLine);
            Map<String, Integer> positions = new HashMap<>();
            for (int index = 0; index < headers.length; index += 1) {
                positions.put(normalizeHeader(headers[index]), index);
            }
            rejectProductId(positions);
            requireHeaders(positions, List.of("categoryid", "name", "slug", "sku", "price"));

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                totalRows += 1;
                try {
                    String[] columns = splitCsvLine(line);
                    ProductRequest request = toProductRequest(columns, positions);
                    productService.create(request);
                    successfulRows += 1;
                } catch (RuntimeException exception) {
                    failedRows += 1;
                    errors.add("Row " + totalRows + ": " + exception.getMessage());
                }
            }

            job.setTotalRows(totalRows);
            job.setSuccessfulRows(successfulRows);
            job.setFailedRows(failedRows);
            job.setErrorReport(errors.isEmpty() ? null : errors.stream().limit(20).collect(Collectors.joining("\n")));
            job.setCompletedAt(LocalDateTime.now());
            job.setStatus(failedRows == 0 ? ImportStatus.COMPLETED : successfulRows == 0 ? ImportStatus.FAILED : ImportStatus.PARTIALLY_COMPLETED);
            return ProductImportJobResponse.from(productImportJobRepository.save(job));
        } catch (IOException exception) {
            job.setStatus(ImportStatus.FAILED);
            job.setCompletedAt(LocalDateTime.now());
            job.setErrorReport("Could not read the uploaded CSV file.");
            productImportJobRepository.save(job);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read the uploaded CSV file.", exception);
        }
    }

    private ProductImportJobResponse importJson(MultipartFile file, User uploadedBy, String filename) {
        ProductImportJob job = new ProductImportJob();
        job.setUploadedBy(uploadedBy);
        job.setFilename(filename);
        job.setFormat("json");
        job.setStatus(ImportStatus.PROCESSING);
        job.setStartedAt(LocalDateTime.now());
        productImportJobRepository.save(job);

        try {
            ObjectMapper objectMapper = new ObjectMapper()
                    .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
            JsonNode root = objectMapper.readTree(file.getInputStream());
            rejectProductId(root);
            List<ProductRequest> products = parseJsonProductRequests(root, objectMapper);

            int totalRows = products.size();
            int successfulRows = 0;
            int failedRows = 0;
            List<String> errors = new ArrayList<>();

            for (int index = 0; index < products.size(); index += 1) {
                ProductRequest request = products.get(index);
                try {
                    productService.create(request);
                    successfulRows += 1;
                } catch (RuntimeException exception) {
                    failedRows += 1;
                    errors.add("Row " + (index + 1) + ": " + exception.getMessage());
                }
            }

            job.setTotalRows(totalRows);
            job.setSuccessfulRows(successfulRows);
            job.setFailedRows(failedRows);
            job.setErrorReport(errors.isEmpty() ? null : errors.stream().limit(20).collect(Collectors.joining("\n")));
            job.setCompletedAt(LocalDateTime.now());
            job.setStatus(failedRows == 0 ? ImportStatus.COMPLETED : successfulRows == 0 ? ImportStatus.FAILED : ImportStatus.PARTIALLY_COMPLETED);
            return ProductImportJobResponse.from(productImportJobRepository.save(job));
        } catch (IOException exception) {
            job.setStatus(ImportStatus.FAILED);
            job.setCompletedAt(LocalDateTime.now());
            job.setErrorReport("Could not read the uploaded JSON file.");
            productImportJobRepository.save(job);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read the uploaded JSON file.", exception);
        }
    }

    private List<ProductRequest> parseJsonProductRequests(JsonNode root, ObjectMapper objectMapper) {
        if (root == null || root.isNull()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The JSON file is empty.");
        }

        if (root.isArray()) {
            return objectMapper.convertValue(root, new TypeReference<List<ProductRequest>>() {});
        }

        if (root.has("products")) {
            return objectMapper.convertValue(root.get("products"), new TypeReference<List<ProductRequest>>() {});
        }

        return List.of(objectMapper.convertValue(root, ProductRequest.class));
    }

    public List<ProductImportJobResponse> findJobs() {
        return productImportJobRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(ProductImportJobResponse::from)
                .toList();
    }

    private void requireHeaders(Map<String, Integer> positions, List<String> requiredHeaders) {
        for (String header : requiredHeaders) {
            if (!positions.containsKey(header)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CSV is missing required column: " + header);
            }
        }
    }

    private void rejectProductId(Map<String, Integer> positions) {
        if (positions.containsKey("id") || positions.containsKey("productid")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Product IDs must be omitted because they are generated automatically.");
        }
    }

    private void rejectProductId(JsonNode root) {
        if (root.isArray()) {
            root.forEach(this::rejectProductIdFromObject);
        } else if (root.has("products") && root.get("products").isArray()) {
            root.get("products").forEach(this::rejectProductIdFromObject);
        } else {
            rejectProductIdFromObject(root);
        }
    }

    private void rejectProductIdFromObject(JsonNode product) {
        product.fieldNames().forEachRemaining(fieldName -> {
            String normalizedFieldName = normalizeHeader(fieldName);
            if ("id".equals(normalizedFieldName) || "productid".equals(normalizedFieldName)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Product IDs must be omitted because they are generated automatically.");
            }
        });
    }

    private String normalizeHeader(String header) {
        return header.trim().toLowerCase(Locale.ROOT).replaceAll("[_\\-\\s]", "");
    }

    private ProductRequest toProductRequest(String[] columns, Map<String, Integer> positions) {
        return new ProductRequest(
                parseLong(value(columns, positions, "categoryid")),
                optional(value(columns, positions, "brand")),
                required(value(columns, positions, "name"), "name"),
                required(value(columns, positions, "slug"), "slug"),
                required(value(columns, positions, "sku"), "sku"),
                optional(value(columns, positions, "description")),
                parseDecimal(required(value(columns, positions, "price"), "price")),
                parseOptionalDecimal(value(columns, positions, "rating"), "rating"),
                parseOptionalInteger(value(columns, positions, "stockquantity")),
                parseOptionalDecimal(value(columns, positions, "weightkg"), "weightKg"),
                parseOptionalDecimal(value(columns, positions, "weightlb"), "weightLb"),
                parseOptionalDecimal(value(columns, positions, "lengthcm"), "lengthCm"),
                parseOptionalDecimal(value(columns, positions, "widthcm"), "widthCm"),
                parseOptionalDecimal(value(columns, positions, "heightcm"), "heightCm"),
                parseOptionalDecimal(value(columns, positions, "lengthin"), "lengthIn"),
                parseOptionalDecimal(value(columns, positions, "widthin"), "widthIn"),
                parseOptionalDecimal(value(columns, positions, "heightin"), "heightIn"),
                parseOptionalBoolean(value(columns, positions, "active")));
    }

    private String value(String[] columns, Map<String, Integer> positions, String header) {
        Integer index = positions.get(header);
        if (index == null || index >= columns.length) {
            return null;
        }
        return columns[index];
    }

    private String required(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " is required.");
        }
        return value.trim();
    }

    private String optional(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }

    private Long parseLong(String value) {
        try {
            return Long.valueOf(value.trim());
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "categoryId must be a valid number.");
        }
    }

    private Integer parseOptionalInteger(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "stockQuantity must be a valid integer.");
        }
    }

    private BigDecimal parseDecimal(String value) {
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "price must be a valid decimal number.");
        }
    }

    private BigDecimal parseOptionalDecimal(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid decimal number.");
        }
    }

    private Boolean parseOptionalBoolean(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String normalizedValue = value.trim().toLowerCase(Locale.ROOT);
        if ("true".equals(normalizedValue)) {
            return Boolean.TRUE;
        }
        if ("false".equals(normalizedValue)) {
            return Boolean.FALSE;
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "active must be true or false.");
    }

    private String[] splitCsvLine(String line) {
        List<String> columns = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean insideQuotes = false;

        for (int index = 0; index < line.length(); index += 1) {
            char currentCharacter = line.charAt(index);

            if (currentCharacter == '"') {
                if (insideQuotes && index + 1 < line.length() && line.charAt(index + 1) == '"') {
                    current.append('"');
                    index += 1;
                } else {
                    insideQuotes = !insideQuotes;
                }
                continue;
            }

            if (currentCharacter == ',' && !insideQuotes) {
                columns.add(current.toString().trim());
                current.setLength(0);
                continue;
            }

            current.append(currentCharacter);
        }

        if (insideQuotes) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CSV contains an unterminated quoted value.");
        }

        columns.add(current.toString().trim());
        return columns.toArray(String[]::new);
    }
}