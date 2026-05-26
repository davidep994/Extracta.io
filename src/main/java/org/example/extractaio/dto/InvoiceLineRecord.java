package org.example.extractaio.dto;

public record InvoiceLineRecord(
        String desc,
        Double price,
        Integer qty,
        Double total
) {}
