package com.davidepinna.extracta.dto;

import com.davidepinna.extracta.model.ExtractionTask;
import com.davidepinna.extracta.model.ExtractionType;

import java.time.Instant;

public record TaskResponse(
        Long id,
        String name,
        String description,
        String extractedData,
        ExtractionType type,
        String status,
        Instant createdAt,
        Instant updatedAt
) {
    public static TaskResponse from(ExtractionTask task) {
        return new TaskResponse(
                task.getId(),
                task.getName(),
                task.getDescription(),
                task.getExtractedData(),
                task.getType(),
                task.getStatus(),
                task.getCreatedAt(),
                task.getUpdatedAt());
    }
}
