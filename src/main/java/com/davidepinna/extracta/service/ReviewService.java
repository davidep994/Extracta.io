package com.davidepinna.extracta.service;

import com.davidepinna.extracta.dto.DocumentResponse;
import com.davidepinna.extracta.dto.RejectDocumentRequest;
import com.davidepinna.extracta.dto.ReviewDetailResponse;
import com.davidepinna.extracta.dto.UpdateInvoiceRequest;
import com.davidepinna.extracta.exception.ConflictException;
import com.davidepinna.extracta.model.DocumentStatus;
import com.davidepinna.extracta.model.Invoice;
import com.davidepinna.extracta.model.InvoiceCorrection;
import com.davidepinna.extracta.model.InvoiceDocument;
import com.davidepinna.extracta.model.InvoiceLine;
import com.davidepinna.extracta.model.UserAccount;
import com.davidepinna.extracta.model.ValidationStatus;
import com.davidepinna.extracta.repository.InvoiceCorrectionRepository;
import com.davidepinna.extracta.repository.InvoiceDocumentRepository;
import com.davidepinna.extracta.repository.InvoiceValidationIssueRepository;
import com.davidepinna.extracta.repository.UserAccountRepository;
import com.davidepinna.extracta.security.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class ReviewService {

    private final InvoiceDocumentRepository documentRepository;
    private final InvoiceValidationIssueRepository issueRepository;
    private final InvoiceCorrectionRepository correctionRepository;
    private final UserAccountRepository userAccountRepository;
    private final CurrentUser currentUser;
    private final SwissInvoiceValidator validator;
    private final AuditService auditService;

    public ReviewService(InvoiceDocumentRepository documentRepository,
                         InvoiceValidationIssueRepository issueRepository,
                         InvoiceCorrectionRepository correctionRepository,
                         UserAccountRepository userAccountRepository,
                         CurrentUser currentUser,
                         SwissInvoiceValidator validator,
                         AuditService auditService) {
        this.documentRepository = documentRepository;
        this.issueRepository = issueRepository;
        this.correctionRepository = correctionRepository;
        this.userAccountRepository = userAccountRepository;
        this.currentUser = currentUser;
        this.validator = validator;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<DocumentResponse> queue(Pageable pageable) {
        return documentRepository
                .findAllByCompanyIdAndStatusOrderByCreatedAtDesc(
                        currentUser.companyId(), DocumentStatus.NEEDS_REVIEW, pageable)
                .map(document -> DocumentResponse.from(document, false));
    }

    @Transactional(readOnly = true)
    public ReviewDetailResponse detail(Long documentId) {
        InvoiceDocument document = requireDocument(documentId);
        return ReviewDetailResponse.from(document,
                document.getInvoice() == null ? List.of()
                        : issueRepository.findAllByInvoiceIdOrderByIdAsc(document.getInvoice().getId()),
                correctionRepository.findAllByDocumentIdOrderByCreatedAtDesc(documentId));
    }

    @Transactional
    public ReviewDetailResponse update(Long documentId, UpdateInvoiceRequest request) {
        InvoiceDocument document = requireReviewable(documentId);
        Invoice invoice = document.getInvoice();
        UserAccount user = userAccountRepository.getReferenceById(currentUser.require().userId());
        List<InvoiceCorrection> corrections = new ArrayList<>();

        track(corrections, document, invoice, user, "issuer", invoice.getIssuer(), request.issuer());
        invoice.setIssuer(request.issuer());
        track(corrections, document, invoice, user, "issuerId", invoice.getIssuerId(), request.issuerId());
        invoice.setIssuerId(request.issuerId());
        track(corrections, document, invoice, user, "client", invoice.getClient(), request.client());
        invoice.setClient(request.client());
        track(corrections, document, invoice, user, "clientId", invoice.getClientId(), request.clientId());
        invoice.setClientId(request.clientId());
        track(corrections, document, invoice, user, "invoiceDate", invoice.getInvoiceDate(), request.invoiceDate());
        invoice.setInvoiceDate(request.invoiceDate());
        track(corrections, document, invoice, user, "dueDate", string(invoice.getDueDate()), string(request.dueDate()));
        invoice.setDueDate(request.dueDate());
        track(corrections, document, invoice, user, "invoiceNumber", invoice.getInvoiceNumber(), request.invoiceNumber());
        invoice.setInvoiceNumber(request.invoiceNumber());
        track(corrections, document, invoice, user, "baseAmount", string(invoice.getBaseAmount()), string(request.baseAmount()));
        invoice.setBaseAmount(request.baseAmount());
        track(corrections, document, invoice, user, "taxAmount", string(invoice.getTaxAmount()), string(request.taxAmount()));
        invoice.setTaxAmount(request.taxAmount());
        track(corrections, document, invoice, user, "totalAmount", string(invoice.getTotalAmount()), string(request.totalAmount()));
        invoice.setTotalAmount(request.totalAmount());
        track(corrections, document, invoice, user, "currency", invoice.getCurrency(), request.currency().toUpperCase());
        invoice.setCurrency(request.currency().toUpperCase());
        track(corrections, document, invoice, user, "paymentIban", invoice.getPaymentIban(), normalize(request.paymentIban()));
        invoice.setPaymentIban(normalize(request.paymentIban()));
        track(corrections, document, invoice, user, "qrIban", invoice.getQrIban(), normalize(request.qrIban()));
        invoice.setQrIban(normalize(request.qrIban()));
        track(corrections, document, invoice, user, "paymentReference", invoice.getPaymentReference(), normalize(request.paymentReference()));
        invoice.setPaymentReference(normalize(request.paymentReference()));
        String referenceType = request.referenceType() == null ? null : request.referenceType().trim().toUpperCase();
        track(corrections, document, invoice, user, "referenceType", invoice.getReferenceType(), referenceType);
        invoice.setReferenceType(referenceType);

        if (request.lines() != null) {
            String oldLines = invoice.getLines().stream()
                    .map(line -> line.getDescription() + "|" + line.getPrice() + "|" + line.getQuantity() + "|" + line.getTotal())
                    .toList().toString();
            String newLines = request.lines().stream()
                    .map(line -> line.description() + "|" + line.price() + "|" + line.quantity() + "|" + line.total())
                    .toList().toString();
            track(corrections, document, invoice, user, "lines", oldLines, newLines);
            invoice.getLines().clear();
            request.lines().forEach(line -> invoice.addLine(
                    new InvoiceLine(line.description(), line.price(), line.quantity(), line.total())));
        }

        correctionRepository.saveAll(corrections);
        validator.validate(invoice);
        auditService.record(document.getCompany(), user, "INVOICE_CORRECTED", "DOCUMENT",
                document.getId(), corrections.size() + " fields corrected");
        return detail(documentId);
    }

    @Transactional
    public DocumentResponse approve(Long documentId) {
        InvoiceDocument document = requireReviewable(documentId);
        var validation = validator.validate(document.getInvoice());
        if (validation.status() == ValidationStatus.INVALID) {
            throw new ConflictException("Invoice cannot be approved while validation is INVALID");
        }
        UserAccount user = userAccountRepository.getReferenceById(currentUser.require().userId());
        document.setStatus(DocumentStatus.APPROVED);
        document.setReviewedBy(user);
        document.setReviewedAt(Instant.now());
        document.setReviewNote(null);
        documentRepository.save(document);
        auditService.record(document.getCompany(), user, "DOCUMENT_APPROVED", "DOCUMENT",
                document.getId(), "Validation " + validation.status() + " score " + validation.score());
        return DocumentResponse.from(document, false);
    }

    @Transactional
    public DocumentResponse reject(Long documentId, RejectDocumentRequest request) {
        InvoiceDocument document = requireReviewable(documentId);
        UserAccount user = userAccountRepository.getReferenceById(currentUser.require().userId());
        document.setStatus(DocumentStatus.REJECTED);
        document.setReviewedBy(user);
        document.setReviewedAt(Instant.now());
        document.setReviewNote(request.reason().trim());
        documentRepository.save(document);
        auditService.record(document.getCompany(), user, "DOCUMENT_REJECTED", "DOCUMENT",
                document.getId(), document.getReviewNote());
        return DocumentResponse.from(document, false);
    }

    private InvoiceDocument requireReviewable(Long documentId) {
        InvoiceDocument document = requireDocument(documentId);
        if (document.getStatus() != DocumentStatus.NEEDS_REVIEW || document.getInvoice() == null) {
            throw new ConflictException("Document is not waiting for review");
        }
        return document;
    }

    private InvoiceDocument requireDocument(Long documentId) {
        return documentRepository.findByIdAndCompanyId(documentId, currentUser.companyId())
                .orElseThrow(() -> new com.davidepinna.extracta.exception.ResourceNotFoundException(documentId));
    }

    private void track(List<InvoiceCorrection> corrections, InvoiceDocument document, Invoice invoice,
                       UserAccount user, String field, String oldValue, String newValue) {
        if (!Objects.equals(oldValue, newValue)) {
            corrections.add(new InvoiceCorrection(document, invoice, user, field, oldValue, newValue));
        }
    }

    private String string(Object value) {
        return value == null ? null : value.toString();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.replaceAll("\\s+", "").toUpperCase();
    }
}
