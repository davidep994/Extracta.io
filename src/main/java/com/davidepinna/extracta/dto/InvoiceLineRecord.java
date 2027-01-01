package com.davidepinna.extracta.dto;

public record InvoiceLineRecord(
        String desc,
        Double price,
        Integer qty,
        Double total
) {}
