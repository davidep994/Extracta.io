package com.davidepinna.extracta.dto;

import com.davidepinna.extracta.model.Invoice;
import com.davidepinna.extracta.model.InvoiceDocument;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RechnungPilotExport(
        String externalSource,
        String externalDocumentId,
        Customer customer,
        String invoiceNumber,
        String issueDate,
        LocalDate dueDate,
        String currency,
        Payment payment,
        List<Line> lines,
        Totals totals
) {
    public record Customer(String name, String externalId) {}
    public record Payment(String iban, String qrIban, String reference, String referenceType) {}
    public record Line(String description, BigDecimal unitPrice, Integer quantity, BigDecimal lineTotal) {}
    public record Totals(BigDecimal netAmount, BigDecimal vatAmount, BigDecimal grossAmount) {}

    public static RechnungPilotExport from(InvoiceDocument document) {
        Invoice invoice = document.getInvoice();
        return new RechnungPilotExport(
                "Extracta",
                document.getId().toString(),
                new Customer(invoice.getClient(), invoice.getClientId()),
                invoice.getInvoiceNumber(),
                invoice.getInvoiceDate(),
                invoice.getDueDate(),
                invoice.getCurrency(),
                new Payment(invoice.getPaymentIban(), invoice.getQrIban(),
                        invoice.getPaymentReference(), invoice.getReferenceType()),
                invoice.getLines().stream()
                        .map(line -> new Line(line.getDescription(), line.getPrice(), line.getQuantity(), line.getTotal()))
                        .toList(),
                new Totals(invoice.getBaseAmount(), invoice.getTaxAmount(), invoice.getTotalAmount()));
    }
}
