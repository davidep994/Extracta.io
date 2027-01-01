package com.davidepinna.extracta.dto;

import com.davidepinna.extracta.model.Invoice;
import com.davidepinna.extracta.model.InvoiceDocument;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record InvoiceExport(
        String source,
        Long documentId,
        Long invoiceId,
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
        Integer validationScore,
        Instant approvedAt,
        List<Line> lines
) {
    public record Line(String description, BigDecimal price, Integer quantity, BigDecimal total) {}

    public static InvoiceExport from(InvoiceDocument document) {
        Invoice invoice = document.getInvoice();
        return new InvoiceExport(
                "Extracta",
                document.getId(),
                invoice.getId(),
                invoice.getIssuer(), invoice.getIssuerId(), invoice.getClient(), invoice.getClientId(),
                invoice.getInvoiceDate(), invoice.getDueDate(), invoice.getInvoiceNumber(),
                invoice.getBaseAmount(), invoice.getTaxAmount(), invoice.getTotalAmount(), invoice.getCurrency(),
                invoice.getPaymentIban(), invoice.getQrIban(), invoice.getPaymentReference(), invoice.getReferenceType(),
                invoice.getValidationScore(), document.getReviewedAt(),
                invoice.getLines().stream()
                        .map(line -> new Line(line.getDescription(), line.getPrice(), line.getQuantity(), line.getTotal()))
                        .toList());
    }
}
