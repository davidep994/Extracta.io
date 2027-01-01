package com.davidepinna.extracta.dto;

import com.davidepinna.extracta.model.Invoice;
import com.davidepinna.extracta.model.InvoiceValidationIssue;
import com.davidepinna.extracta.model.ValidationSeverity;
import com.davidepinna.extracta.model.ValidationStatus;

import java.time.Instant;
import java.util.List;

public record ValidationResponse(
        Long documentId,
        Long invoiceId,
        ValidationStatus status,
        Integer score,
        Instant validatedAt,
        List<Issue> issues
) {
    public record Issue(String code, ValidationSeverity severity, String field, String message) {}

    public static ValidationResponse from(Long documentId, Invoice invoice, List<InvoiceValidationIssue> issues) {
        return new ValidationResponse(
                documentId,
                invoice.getId(),
                invoice.getValidationStatus(),
                invoice.getValidationScore(),
                invoice.getValidatedAt(),
                issues.stream()
                        .map(i -> new Issue(i.getCode(), i.getSeverity(), i.getFieldName(), i.getMessage()))
                        .toList());
    }
}
