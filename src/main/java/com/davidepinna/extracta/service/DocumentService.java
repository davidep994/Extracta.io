package com.davidepinna.extracta.service;

import com.davidepinna.extracta.dto.DocumentResponse;
import com.davidepinna.extracta.dto.ValidationResponse;
import com.davidepinna.extracta.exception.ResourceNotFoundException;
import com.davidepinna.extracta.model.DocumentStatus;
import com.davidepinna.extracta.model.InvoiceDocument;
import com.davidepinna.extracta.model.InvoiceDocumentContent;
import com.davidepinna.extracta.repository.CompanyRepository;
import com.davidepinna.extracta.repository.InvoiceDocumentContentRepository;
import com.davidepinna.extracta.repository.InvoiceDocumentRepository;
import com.davidepinna.extracta.repository.InvoiceValidationIssueRepository;
import com.davidepinna.extracta.repository.UserAccountRepository;
import com.davidepinna.extracta.security.AuthenticatedUser;
import com.davidepinna.extracta.security.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class DocumentService {

    private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    private final InvoiceDocumentRepository documentRepository;
    private final InvoiceDocumentContentRepository contentRepository;
    private final CompanyRepository companyRepository;
    private final UserAccountRepository userAccountRepository;
    private final CurrentUser currentUser;
    private final AuditService auditService;
    private final InvoiceValidationIssueRepository validationIssueRepository;
    private final long maxSizeBytes;

    public DocumentService(InvoiceDocumentRepository documentRepository,
                           InvoiceDocumentContentRepository contentRepository,
                           CompanyRepository companyRepository,
                           UserAccountRepository userAccountRepository,
                           CurrentUser currentUser,
                           AuditService auditService,
                           InvoiceValidationIssueRepository validationIssueRepository,
                           @Value("${extracta.documents.max-size-bytes:10485760}") long maxSizeBytes) {
        this.documentRepository = documentRepository;
        this.contentRepository = contentRepository;
        this.companyRepository = companyRepository;
        this.userAccountRepository = userAccountRepository;
        this.currentUser = currentUser;
        this.auditService = auditService;
        this.validationIssueRepository = validationIssueRepository;
        this.maxSizeBytes = maxSizeBytes;
    }

    @Transactional
    public DocumentResponse upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("The file is empty");
        }
        if (file.getSize() > maxSizeBytes) {
            throw new IllegalArgumentException("PDF exceeds the maximum size of " + maxSizeBytes + " bytes");
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read the uploaded file", e);
        }
        if (!isPdf(content)) {
            throw new IllegalArgumentException("Only native PDF files are supported");
        }

        AuthenticatedUser current = currentUser.require();
        String sha256 = sha256(content);
        var existing = documentRepository.findByCompanyIdAndSha256(current.companyId(), sha256);
        if (existing.isPresent()) {
            return DocumentResponse.from(existing.get(), true);
        }

        InvoiceDocument document = new InvoiceDocument();
        document.setCompany(companyRepository.getReferenceById(current.companyId()));
        document.setUploadedBy(userAccountRepository.getReferenceById(current.userId()));
        document.setOriginalFilename(safeFilename(file.getOriginalFilename()));
        document.setContentType("application/pdf");
        document.setSizeBytes(content.length);
        document.setSha256(sha256);
        document.setStatus(DocumentStatus.UPLOADED);
        documentRepository.save(document);
        contentRepository.save(new InvoiceDocumentContent(document, content));
        auditService.record(document.getCompany(), document.getUploadedBy(),
                "DOCUMENT_UPLOADED", "DOCUMENT", document.getId(), document.getOriginalFilename());
        return DocumentResponse.from(document, false);
    }

    @Transactional(readOnly = true)
    public Page<DocumentResponse> list(DocumentStatus status, Pageable pageable) {
        Long companyId = currentUser.companyId();
        Page<InvoiceDocument> page = status == null
                ? documentRepository.findAllByCompanyIdOrderByCreatedAtDesc(companyId, pageable)
                : documentRepository.findAllByCompanyIdAndStatusOrderByCreatedAtDesc(companyId, status, pageable);
        return page.map(document -> DocumentResponse.from(document, false));
    }

    @Transactional(readOnly = true)
    public DocumentResponse get(Long id) {
        return DocumentResponse.from(requireDocument(id), false);
    }

    @Transactional(readOnly = true)
    public ValidationResponse validation(Long id) {
        InvoiceDocument document = requireDocument(id);
        if (document.getInvoice() == null) {
            throw new IllegalArgumentException("Document has no extracted invoice yet");
        }
        return ValidationResponse.from(document.getId(), document.getInvoice(),
                validationIssueRepository.findAllByInvoiceIdOrderByIdAsc(document.getInvoice().getId()));
    }

    @Transactional
    public DocumentResponse requestProcessing(Long id) {
        InvoiceDocument document = requireDocument(id);
        if (document.getStatus() == DocumentStatus.PROCESSING) {
            throw new IllegalArgumentException("Document is already processing");
        }
        if (document.getStatus() == DocumentStatus.APPROVED || document.getStatus() == DocumentStatus.REJECTED) {
            throw new IllegalArgumentException("Approved or rejected documents cannot be reprocessed");
        }
        document.setStatus(DocumentStatus.UPLOADED);
        document.setErrorMessage(null);
        documentRepository.save(document);
        return DocumentResponse.from(document, false);
    }

    @Transactional(readOnly = true)
    public InvoiceDocument requireDocument(Long id) {
        return documentRepository.findByIdAndCompanyId(id, currentUser.companyId())
                .orElseThrow(() -> new ResourceNotFoundException(id));
    }

    private boolean isPdf(byte[] content) {
        if (content.length < PDF_MAGIC.length) {
            return false;
        }
        for (int i = 0; i < PDF_MAGIC.length; i++) {
            if (content[i] != PDF_MAGIC[i]) {
                return false;
            }
        }
        return true;
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    private String safeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "invoice.pdf";
        }
        String normalized = filename.replace('\\', '/');
        String base = normalized.substring(normalized.lastIndexOf('/') + 1).trim();
        if (base.isBlank()) {
            return "invoice.pdf";
        }
        return base.length() <= 255 ? base : base.substring(base.length() - 255);
    }
}
