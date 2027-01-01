package com.davidepinna.extracta.dto;

import com.davidepinna.extracta.model.DocumentStatus;
import com.davidepinna.extracta.model.Invoice;
import com.davidepinna.extracta.model.InvoiceCorrection;
import com.davidepinna.extracta.model.InvoiceDocument;
import com.davidepinna.extracta.model.InvoiceValidationIssue;
import com.davidepinna.extracta.model.ValidationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record ReviewDetailResponse(
        Long documentId,
        DocumentStatus documentStatus,
        String originalFilename,
        String extractedText,
        InvoiceData invoice,
        ValidationResponse validation,
        List<Correction> corrections,
        Instant reviewedAt,
        String reviewNote
) {
    public record InvoiceData(
            Long id,
            String issuer,
            String issuerId,
            String client,
            String clientId,
            String invoiceDate,
            LocalDate dueDate,
            String invoiceNumber,
            BigDecimal baseAmount,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            String currency,
            String paymentIban,
            String qrIban,
            String paymentReference,
            String referenceType,
            ValidationStatus validationStatus,
            Integer validationScore,
            List<Line> lines
    ) {}

    public record Line(Long id, String description, BigDecimal price, Integer quantity, BigDecimal total) {}

    public record Correction(String field, String oldValue, String newValue, Instant createdAt) {}

    public static ReviewDetailResponse from(InvoiceDocument document,
                                            List<InvoiceValidationIssue> issues,
                                            List<InvoiceCorrection> corrections) {
        Invoice invoice = document.getInvoice();
        InvoiceData data = invoice == null ? null : new InvoiceData(
                invoice.getId(), invoice.getIssuer(), invoice.getIssuerId(), invoice.getClient(), invoice.getClientId(),
                invoice.getInvoiceDate(), invoice.getDueDate(), invoice.getInvoiceNumber(),
                invoice.getBaseAmount(), invoice.getTaxAmount(), invoice.getTotalAmount(), invoice.getCurrency(),
                invoice.getPaymentIban(), invoice.getQrIban(), invoice.getPaymentReference(), invoice.getReferenceType(),
                invoice.getValidationStatus(), invoice.getValidationScore(),
                invoice.getLines().stream()
                        .map(line -> new Line(line.getId(), line.getDescription(), line.getPrice(), line.getQuantity(), line.getTotal()))
                        .toList());
        ValidationResponse validation = invoice == null ? null : ValidationResponse.from(document.getId(), invoice, issues);
        return new ReviewDetailResponse(
                document.getId(), document.getStatus(), document.getOriginalFilename(), document.getExtractedText(),
                data, validation,
                corrections.stream()
                        .map(c -> new Correction(c.getFieldName(), c.getOldValue(), c.getNewValue(), c.getCreatedAt()))
                        .toList(),
                document.getReviewedAt(), document.getReviewNote());
    }
}
