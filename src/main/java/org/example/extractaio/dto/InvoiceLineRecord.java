package org.example.extractaio.dto;

public record InvoiceLineRecord(
        String desc,    // Antes: description
        Double price,   // Antes: pricePerUnit
        Integer qty,    // Antes: quantity
        Double total    // Antes: totalPrice
) {}
