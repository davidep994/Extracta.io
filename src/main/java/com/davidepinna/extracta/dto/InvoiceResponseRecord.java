package com.davidepinna.extracta.dto;

import java.util.List;

public record InvoiceResponseRecord(
        String issuer,
        String issuerId,
        String client,
        String clientId,
        String date,
        String invNum,
        List<InvoiceLineRecord> lines,
        Double base,
        Double tax,
        Double total,
        String currency
) {}
