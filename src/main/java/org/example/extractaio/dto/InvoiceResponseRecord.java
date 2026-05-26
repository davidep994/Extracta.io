package org.example.extractaio.dto;

import java.util.List;

public record InvoiceResponseRecord(
        String issuer,    // Antes: issuerName
        String issuerId,  // Antes: issuerTaxId
        String client,    // Antes: clientName
        String clientId,  // Antes: clientTaxId
        String date,      // Antes: issueDate
        String invNum,    // Antes: invoiceNumber
        List<InvoiceLineRecord> lines,
        Double base,      // Antes: baseAmount
        Double tax,       // Antes: taxAmount
        Double total,     // Antes: totalAmount
        String currency
) {}
