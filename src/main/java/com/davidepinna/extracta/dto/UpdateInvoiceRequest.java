package com.davidepinna.extracta.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record UpdateInvoiceRequest(
        @NotBlank @Size(max = 255) String issuer,
        String issuerId,
        @NotBlank @Size(max = 255) String client,
        String clientId,
        @NotBlank String invoiceDate,
        LocalDate dueDate,
        @NotBlank @Size(max = 255) String invoiceNumber,
        @NotNull @DecimalMin("0.00") BigDecimal baseAmount,
        @NotNull @DecimalMin("0.00") BigDecimal taxAmount,
        @NotNull @DecimalMin("0.01") BigDecimal totalAmount,
        @NotBlank @Size(min = 3, max = 3) String currency,
        String paymentIban,
        String qrIban,
        String paymentReference,
        String referenceType,
        @Valid List<Line> lines
) {
    public record Line(
            @NotBlank @Size(max = 255) String description,
            @NotNull @DecimalMin("0.00") BigDecimal price,
            @NotNull Integer quantity,
            @NotNull @DecimalMin("0.00") BigDecimal total
    ) {}
}
