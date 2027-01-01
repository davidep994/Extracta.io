package com.davidepinna.extracta.dto;

import com.davidepinna.extracta.model.DocumentStatus;
import com.davidepinna.extracta.model.InvoiceDocument;

import java.time.Instant;

public record DocumentResponse(
        Long id,
        String originalFilename,
        String contentType,
        long sizeBytes,
        String sha256,
        DocumentStatus status,
        Long invoiceId,
        String errorMessage,
        int attemptCount,
        Instant createdAt,
        Instant updatedAt,
        String promptVersion,
        String modelName,
        Instant processedAt,
        boolean duplicate
) {
    public static DocumentResponse from(InvoiceDocument document, boolean duplicate) {
        return new DocumentResponse(
                document.getId(),
                document.getOriginalFilename(),
                document.getContentType(),
                document.getSizeBytes(),
                document.getSha256(),
                document.getStatus(),
                document.getInvoice() == null ? null : document.getInvoice().getId(),
                document.getErrorMessage(),
                document.getAttemptCount(),
                document.getCreatedAt(),
                document.getUpdatedAt(),
                document.getPromptVersion(),
                document.getModelName(),
                document.getProcessedAt(),
                duplicate);
    }
}
