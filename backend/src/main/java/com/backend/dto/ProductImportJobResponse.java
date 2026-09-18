package com.backend.dto;

import java.time.LocalDateTime;

import com.backend.entity.ProductImportJob;

public record ProductImportJobResponse(
        Long id,
        String filename,
        String format,
        String status,
        Integer totalRows,
        Integer successfulRows,
        Integer failedRows,
        String errorReport,
        LocalDateTime createdAt,
        LocalDateTime startedAt,
        LocalDateTime completedAt) {

    public static ProductImportJobResponse from(ProductImportJob job) {
        return new ProductImportJobResponse(
                job.getId(),
                job.getFilename(),
                job.getFormat(),
                job.getStatus().name(),
                job.getTotalRows(),
                job.getSuccessfulRows(),
                job.getFailedRows(),
                job.getErrorReport(),
                job.getCreatedAt(),
                job.getStartedAt(),
                job.getCompletedAt());
    }
}