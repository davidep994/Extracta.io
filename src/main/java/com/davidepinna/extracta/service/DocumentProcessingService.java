package com.davidepinna.extracta.service;

import com.davidepinna.extracta.model.DocumentStatus;
import com.davidepinna.extracta.model.Invoice;
import com.davidepinna.extracta.model.InvoiceDocument;
import com.davidepinna.extracta.repository.InvoiceDocumentContentRepository;
import com.davidepinna.extracta.repository.InvoiceDocumentRepository;
import com.davidepinna.extracta.repository.InvoiceRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DocumentProcessingService {

    private final InvoiceDocumentRepository documentRepository;
    private final InvoiceDocumentContentRepository contentRepository;
    private final InvoiceRepository invoiceRepository;
    private final ExtractionService extractionService;
    private final AuditService auditService;
    private final SwissInvoiceValidator validator;
    private final String modelName;

    public DocumentProcessingService(InvoiceDocumentRepository documentRepository,
                                     InvoiceDocumentContentRepository contentRepository,
                                     InvoiceRepository invoiceRepository,
                                     ExtractionService extractionService,
                                     AuditService auditService,
                                     SwissInvoiceValidator validator,
                                     @org.springframework.beans.factory.annotation.Value("${spring.ai.ollama.chat.model:llama3}") String modelName) {
        this.documentRepository = documentRepository;
        this.contentRepository = contentRepository;
        this.invoiceRepository = invoiceRepository;
        this.extractionService = extractionService;
        this.auditService = auditService;
        this.validator = validator;
        this.modelName = modelName;
    }

    @Async("taskExecutor")
    public void processAsync(Long documentId) {
        processNow(documentId);
    }

    @Transactional
    public void processNow(Long documentId) {
        InvoiceDocument document = documentRepository.findById(documentId).orElse(null);
        if (document == null || document.getStatus() == DocumentStatus.PROCESSING
                || document.getStatus() == DocumentStatus.APPROVED
                || document.getStatus() == DocumentStatus.REJECTED) {
            return;
        }

        document.setStatus(DocumentStatus.PROCESSING);
        document.setAttemptCount(document.getAttemptCount() + 1);
        document.setErrorMessage(null);
        documentRepository.saveAndFlush(document);

        try {
            byte[] content = contentRepository.findById(documentId)
                    .orElseThrow(() -> new IllegalStateException("Document content is missing"))
                    .getContent();
            String text = extractText(content);
            document.setExtractedText(text);

            Invoice previousInvoice = document.getInvoice();
            var extracted = extractionService.extractInvoiceFromText(text, document.getCompany());
            if (extracted.invoice() == null) {
                throw new IllegalStateException("The AI model returned no structured invoice data");
            }
            var validation = validator.validate(extracted.invoice());
            document.setInvoice(extracted.invoice());
            document.setPromptVersion(ExtractionService.PROMPT_VERSION);
            document.setModelName(modelName);
            document.setProcessedAt(java.time.Instant.now());
            document.setStatus(DocumentStatus.NEEDS_REVIEW);
            document.setErrorMessage(null);
            documentRepository.save(document);
            if (previousInvoice != null && !previousInvoice.getId().equals(extracted.invoice().getId())) {
                invoiceRepository.delete(previousInvoice);
            }
            auditService.record(document.getCompany(), document.getUploadedBy(),
                    "DOCUMENT_PROCESSED", "DOCUMENT", document.getId(),
                    "Invoice " + extracted.invoice().getId() + " needs review; validation "
                            + validation.status() + " score " + validation.score());
        } catch (Exception e) {
            document.setStatus(DocumentStatus.FAILED);
            document.setErrorMessage(readableError(e));
            documentRepository.save(document);
            auditService.record(document.getCompany(), document.getUploadedBy(),
                    "DOCUMENT_PROCESSING_FAILED", "DOCUMENT", document.getId(), document.getErrorMessage());
        }
    }

    private String extractText(byte[] content) {
        try (PDDocument pdf = Loader.loadPDF(new RandomAccessReadBuffer(content))) {
            String text = new PDFTextStripper().getText(pdf);
            if (text == null || text.isBlank()) {
                throw new IllegalArgumentException("The PDF contains no extractable text; scanned PDFs are not supported yet");
            }
            return text;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Could not read the PDF", e);
        }
    }

    private String readableError(Exception e) {
        String message = e.getMessage();
        if (message == null || message.isBlank()) {
            message = e.getClass().getSimpleName();
        }
        message = message.replaceAll("\\s+", " ").trim();
        return message.length() <= 1000 ? message : message.substring(0, 1000);
    }
}
