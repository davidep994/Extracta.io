package com.davidepinna.extracta.dto;

public record InvoiceListResponse(
        Long id,
        String issuer,
        String client,
        String date,
        String invNum,
        Double total,
        String currency
) {}
