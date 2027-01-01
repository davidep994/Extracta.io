package com.davidepinna.extracta.service;

import com.davidepinna.extracta.model.DocumentStatus;
import com.davidepinna.extracta.model.InvoiceDocument;
import com.davidepinna.extracta.repository.InvoiceDocumentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Component
public class StuckDocumentRecoveryJob {

    private static final Logger log = LoggerFactory.getLogger(StuckDocumentRecoveryJob.class);

    private final InvoiceDocumentRepository documentRepository;
    private final DocumentProcessingService processingService;
    private final AuditService auditService;
    private final Duration stuckAfter;
    private final int maxAttempts;

    public StuckDocumentRecoveryJob(InvoiceDocumentRepository documentRepository,
                                    DocumentProcessingService processingService,
                                    AuditService auditService,
                                    @Value("${extracta.documents.stuck-after-minutes:15}") long stuckAfterMinutes,
                                    @Value("${extracta.documents.max-attempts:3}") int maxAttempts) {
        this.documentRepository = documentRepository;
        this.processingService = processingService;
        this.auditService = auditService;
        this.stuckAfter = Duration.ofMinutes(stuckAfterMinutes);
        this.maxAttempts = maxAttempts;
    }

    @Scheduled(fixedDelayString = "${extracta.documents.recovery-delay-ms:300000}")
    public void recoverStuckDocuments() {
        recoverStuckDocuments(Instant.now());
    }

    @Transactional
    public int recoverStuckDocuments(Instant now) {
        List<InvoiceDocument> stuck = documentRepository.findAllByStatusAndUpdatedAtBefore(
                DocumentStatus.PROCESSING, now.minus(stuckAfter));
        int recovered = 0;
        for (InvoiceDocument document : stuck) {
            if (document.getAttemptCount() >= maxAttempts) {
                document.setStatus(DocumentStatus.FAILED);
                document.setErrorMessage("Processing timed out after " + document.getAttemptCount() + " attempts");
                documentRepository.save(document);
                auditService.record(document.getCompany(), document.getUploadedBy(),
                        "DOCUMENT_PROCESSING_TIMED_OUT", "DOCUMENT", document.getId(), document.getErrorMessage());
            } else {
                document.setStatus(DocumentStatus.UPLOADED);
                document.setErrorMessage("Recovered after processing timeout; retry scheduled");
                documentRepository.save(document);
                auditService.record(document.getCompany(), document.getUploadedBy(),
                        "DOCUMENT_PROCESSING_RECOVERED", "DOCUMENT", document.getId(), document.getErrorMessage());
                processingService.processAsync(document.getId());
            }
            recovered++;
        }
        if (recovered > 0) {
            log.info("Recovered {} stuck invoice documents", recovered);
        }
        return recovered;
    }
}
