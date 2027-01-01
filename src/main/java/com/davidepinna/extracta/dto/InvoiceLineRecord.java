package com.davidepinna.extracta.dto;

import java.math.BigDecimal;

public record InvoiceLineRecord(
        String desc,
        BigDecimal price,
        Integer qty,
        BigDecimal total
) {}
