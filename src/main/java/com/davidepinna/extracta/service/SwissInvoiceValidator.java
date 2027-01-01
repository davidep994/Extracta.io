package com.davidepinna.extracta.service;

import com.davidepinna.extracta.model.Invoice;
import com.davidepinna.extracta.model.InvoiceLine;
import com.davidepinna.extracta.model.InvoiceValidationIssue;
import com.davidepinna.extracta.model.ValidationSeverity;
import com.davidepinna.extracta.model.ValidationStatus;
import com.davidepinna.extracta.repository.InvoiceValidationIssueRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class SwissInvoiceValidator {

    private static final BigDecimal TOLERANCE = new BigDecimal("0.02");
    private static final List<BigDecimal> MWST_RATES = List.of(
            BigDecimal.ZERO,
            new BigDecimal("0.026"),
            new BigDecimal("0.038"),
            new BigDecimal("0.081"));
    private static final Set<String> SUPPORTED_CURRENCIES = Set.of("CHF", "EUR");

    private final InvoiceValidationIssueRepository issueRepository;

    public SwissInvoiceValidator(InvoiceValidationIssueRepository issueRepository) {
        this.issueRepository = issueRepository;
    }

    @Transactional
    public ValidationResult validate(Invoice invoice) {
        List<Issue> issues = new ArrayList<>();
        requireText(invoice.getIssuer(), "ISSUER_MISSING", "issuer", "Issuer is missing", issues);
        requireText(invoice.getClient(), "CLIENT_MISSING", "client", "Client is missing", issues);
        requireText(invoice.getInvoiceNumber(), "INVOICE_NUMBER_MISSING", "invoiceNumber",
                "Invoice number is missing", issues);
        if (parseDate(invoice.getInvoiceDate()) == null) {
            issues.add(error("INVOICE_DATE_INVALID", "invoiceDate", "Invoice date is missing or not ISO yyyy-MM-dd"));
        }
        if (invoice.getDueDate() != null && parseDate(invoice.getInvoiceDate()) != null
                && invoice.getDueDate().isBefore(parseDate(invoice.getInvoiceDate()))) {
            issues.add(error("DUE_DATE_BEFORE_INVOICE_DATE", "dueDate", "Due date is before invoice date"));
        }
        if (invoice.getCurrency() == null || !SUPPORTED_CURRENCIES.contains(invoice.getCurrency().trim().toUpperCase())) {
            issues.add(error("CURRENCY_UNSUPPORTED", "currency", "Currency must be CHF or EUR"));
        }

        validateAmounts(invoice, issues);
        validatePaymentDetails(invoice, issues);

        int score = Math.max(0, 100 - issues.stream()
                .mapToInt(issue -> issue.severity() == ValidationSeverity.ERROR ? 25 : 10)
                .sum());
        ValidationStatus status = issues.stream().anyMatch(i -> i.severity() == ValidationSeverity.ERROR)
                ? ValidationStatus.INVALID
                : issues.isEmpty() ? ValidationStatus.VALID : ValidationStatus.WARNINGS;

        invoice.setValidationStatus(status);
        invoice.setValidationScore(score);
        invoice.setValidatedAt(Instant.now());

        if (invoice.getId() != null) {
            issueRepository.deleteAllByInvoiceId(invoice.getId());
            issueRepository.saveAll(issues.stream()
                    .map(i -> new InvoiceValidationIssue(invoice, i.code(), i.severity(), i.field(), i.message()))
                    .toList());
        }
        return new ValidationResult(status, score, List.copyOf(issues));
    }

    private void validateAmounts(Invoice invoice, List<Issue> issues) {
        BigDecimal base = invoice.getBaseAmount();
        BigDecimal tax = invoice.getTaxAmount();
        BigDecimal total = invoice.getTotalAmount();
        if (base == null || tax == null || total == null) {
            issues.add(error("AMOUNTS_MISSING", "amounts", "Base, MWST and total amounts are required"));
            return;
        }
        if (base.signum() < 0 || tax.signum() < 0 || total.signum() <= 0) {
            issues.add(error("AMOUNTS_NOT_POSITIVE", "amounts", "Amounts must not be negative and total must be positive"));
        }
        if (base.add(tax).subtract(total).abs().compareTo(TOLERANCE) > 0) {
            issues.add(error("TOTAL_MISMATCH", "totalAmount", "Base plus MWST does not equal total"));
        }
        if (invoice.getLines() == null || invoice.getLines().isEmpty()) {
            issues.add(warning("LINES_MISSING", "lines", "No invoice lines were extracted"));
        } else {
            BigDecimal lineSum = BigDecimal.ZERO;
            for (InvoiceLine line : invoice.getLines()) {
                if (line.getPrice() == null || line.getQuantity() == null || line.getTotal() == null) {
                    issues.add(error("LINE_AMOUNTS_MISSING", "lines", "Every line needs price, quantity and total"));
                    continue;
                }
                BigDecimal expected = line.getPrice().multiply(BigDecimal.valueOf(line.getQuantity()));
                if (expected.subtract(line.getTotal()).abs().compareTo(TOLERANCE) > 0) {
                    issues.add(error("LINE_TOTAL_MISMATCH", "lines",
                            "Line total does not equal price times quantity: " + line.getDescription()));
                }
                lineSum = lineSum.add(line.getTotal());
            }
            if (lineSum.subtract(base).abs().compareTo(TOLERANCE) > 0) {
                issues.add(error("LINES_BASE_MISMATCH", "baseAmount", "Sum of lines does not equal base amount"));
            }
        }
        if (base.signum() > 0) {
            boolean rateMatches = MWST_RATES.stream().anyMatch(rate ->
                    base.multiply(rate).setScale(2, RoundingMode.HALF_UP).subtract(tax).abs().compareTo(TOLERANCE) <= 0);
            if (!rateMatches) {
                issues.add(warning("MWST_RATE_UNUSUAL", "taxAmount",
                        "MWST amount does not match Swiss rates 0%, 2.6%, 3.8% or 8.1%"));
            }
        }
    }

    private void validatePaymentDetails(Invoice invoice, List<Issue> issues) {
        String iban = normalize(invoice.getPaymentIban());
        String qrIban = normalize(invoice.getQrIban());
        String reference = normalize(invoice.getPaymentReference());
        String referenceType = invoice.getReferenceType() == null ? null : invoice.getReferenceType().trim().toUpperCase();

        if (iban == null && qrIban == null) {
            issues.add(warning("IBAN_MISSING", "paymentIban", "No payment IBAN or QR-IBAN was extracted"));
        }
        if (iban != null && !isValidIban(iban)) {
            issues.add(error("IBAN_INVALID", "paymentIban", "Payment IBAN check digits are invalid"));
        }
        if (qrIban != null && !isValidQrIban(qrIban)) {
            issues.add(error("QR_IBAN_INVALID", "qrIban", "QR-IBAN is invalid or outside the QR-IID range"));
        }
        if (referenceType != null && !referenceType.equals("QRR") && !referenceType.equals("SCOR") && !referenceType.equals("NON")) {
            issues.add(error("REFERENCE_TYPE_INVALID", "referenceType", "Reference type must be QRR, SCOR or NON"));
        }
        if ("QRR".equals(referenceType)) {
            if (qrIban == null) {
                issues.add(error("QRR_WITHOUT_QR_IBAN", "qrIban", "QRR reference requires a QR-IBAN"));
            }
            if (!isValidQrr(reference)) {
                issues.add(error("QRR_INVALID", "paymentReference", "QRR reference must be 27 digits with a valid check digit"));
            }
        }
        if ("SCOR".equals(referenceType) && !isValidScor(reference)) {
            issues.add(error("SCOR_INVALID", "paymentReference", "SCOR reference must be a valid RF creditor reference"));
        }
        if (reference != null && referenceType == null) {
            issues.add(warning("REFERENCE_TYPE_MISSING", "referenceType", "Payment reference has no reference type"));
        }
    }

    public boolean isValidIban(String value) {
        String iban = normalize(value);
        if (iban == null || iban.length() < 15 || iban.length() > 34 || !iban.matches("[A-Z]{2}[0-9]{2}[A-Z0-9]+")) {
            return false;
        }
        if ((iban.startsWith("CH") || iban.startsWith("LI")) && iban.length() != 21) {
            return false;
        }
        return mod97(iban.substring(4) + iban.substring(0, 4)) == 1;
    }

    public boolean isValidQrIban(String value) {
        String iban = normalize(value);
        if (!isValidIban(iban) || !(iban.startsWith("CH") || iban.startsWith("LI"))) {
            return false;
        }
        int iid = Integer.parseInt(iban.substring(4, 9));
        return iid >= 30000 && iid <= 31999;
    }

    public boolean isValidQrr(String value) {
        String reference = normalize(value);
        if (reference == null || !reference.matches("[0-9]{27}")) {
            return false;
        }
        int[] table = {0, 9, 4, 6, 8, 2, 7, 1, 3, 5};
        int carry = 0;
        for (int i = 0; i < 26; i++) {
            carry = table[(carry + Character.getNumericValue(reference.charAt(i))) % 10];
        }
        int check = (10 - carry) % 10;
        return check == Character.getNumericValue(reference.charAt(26));
    }

    public boolean isValidScor(String value) {
        String reference = normalize(value);
        return reference != null
                && reference.matches("RF[0-9]{2}[A-Z0-9]{1,21}")
                && mod97(reference.substring(4) + reference.substring(0, 4)) == 1;
    }

    private int mod97(String value) {
        int remainder = 0;
        for (char c : value.toCharArray()) {
            if (Character.isDigit(c)) {
                remainder = (remainder * 10 + Character.getNumericValue(c)) % 97;
            } else {
                int converted = c - 'A' + 10;
                remainder = (remainder * 10 + converted / 10) % 97;
                remainder = (remainder * 10 + converted % 10) % 97;
            }
        }
        return remainder;
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private void requireText(String value, String code, String field, String message, List<Issue> issues) {
        if (value == null || value.isBlank()) {
            issues.add(error(code, field, message));
        }
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.replaceAll("\\s+", "").toUpperCase();
    }

    private Issue error(String code, String field, String message) {
        return new Issue(code, ValidationSeverity.ERROR, field, message);
    }

    private Issue warning(String code, String field, String message) {
        return new Issue(code, ValidationSeverity.WARNING, field, message);
    }

    public record Issue(String code, ValidationSeverity severity, String field, String message) {}
    public record ValidationResult(ValidationStatus status, int score, List<Issue> issues) {}
}
