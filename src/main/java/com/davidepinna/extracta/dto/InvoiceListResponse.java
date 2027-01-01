package com.davidepinna.extracta.dto;

import java.math.BigDecimal;

public record InvoiceListResponse(
        Long id,
        String issuer,
        String client,
        String date,
        String invNum,
        BigDecimal total,
        String currency
) {}
