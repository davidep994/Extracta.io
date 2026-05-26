package org.example.extractaio.dto;

public record InvoiceListResponse(
        Long id,
        String issuer,
        String client,
        String date,
        String invNum,
        Double total,
        String currency
) {}
