package com.davidepinna.extracta.dto;

import java.math.BigDecimal;

public record RechnungPilotSendResponse(
        Long invoiceId,
        String status,
        BigDecimal totalGross,
        String externalSource,
        String externalDocumentId,
        boolean replayed) {
}
