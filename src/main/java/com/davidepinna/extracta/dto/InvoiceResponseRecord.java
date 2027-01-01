package com.davidepinna.extracta.dto;

import java.math.BigDecimal;
import java.util.List;

public record InvoiceResponseRecord(
        String issuer,
        String issuerId,
        String client,
        String clientId,
        String date,
        String invNum,
        List<InvoiceLineRecord> lines,
        BigDecimal base,
        BigDecimal tax,
        BigDecimal total,
        String currency
) {}
