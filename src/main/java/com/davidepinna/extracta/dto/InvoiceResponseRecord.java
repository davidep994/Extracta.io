package com.davidepinna.extracta.dto;

import java.math.BigDecimal;
import java.util.List;

public record InvoiceResponseRecord(
        String issuer,
        String issuerId,
        String client,
        String clientId,
        String date,
        String dueDate,
        String invNum,
        List<InvoiceLineRecord> lines,
        BigDecimal base,
        BigDecimal tax,
        BigDecimal total,
        String currency,
        String paymentIban,
        String qrIban,
        String paymentReference,
        String referenceType
) {}
