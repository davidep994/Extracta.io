package com.davidepinna.extracta.service;

import com.davidepinna.extracta.dto.InvoiceExport;
import com.davidepinna.extracta.dto.RechnungPilotExport;
import com.davidepinna.extracta.dto.RechnungPilotSendResponse;
import com.davidepinna.extracta.exception.ConflictException;
import com.davidepinna.extracta.exception.ResourceNotFoundException;
import com.davidepinna.extracta.model.DocumentStatus;
import com.davidepinna.extracta.model.InvoiceDocument;
import com.davidepinna.extracta.repository.InvoiceDocumentRepository;
import com.davidepinna.extracta.repository.UserAccountRepository;
import com.davidepinna.extracta.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ExportService {

    private final InvoiceDocumentRepository documentRepository;
    private final UserAccountRepository userAccountRepository;
    private final CurrentUser currentUser;
    private final AuditService auditService;
    private final RechnungPilotClient rechnungPilotClient;

    public ExportService(InvoiceDocumentRepository documentRepository,
                         UserAccountRepository userAccountRepository,
                         CurrentUser currentUser,
                         AuditService auditService,
                         RechnungPilotClient rechnungPilotClient) {
        this.documentRepository = documentRepository;
        this.userAccountRepository = userAccountRepository;
        this.currentUser = currentUser;
        this.auditService = auditService;
        this.rechnungPilotClient = rechnungPilotClient;
    }

    @Transactional
    public InvoiceExport exportJson(Long documentId) {
        InvoiceDocument document = requireApproved(documentId);
        audit(document, "DOCUMENT_EXPORTED_JSON");
        return InvoiceExport.from(document);
    }

    @Transactional
    public RechnungPilotExport exportRechnungPilot(Long documentId) {
        InvoiceDocument document = requireApproved(documentId);
        audit(document, "DOCUMENT_EXPORTED_RECHNUNGPILOT");
        return RechnungPilotExport.from(document);
    }

    @Transactional
    public RechnungPilotSendResponse sendToRechnungPilot(Long documentId) {
        InvoiceDocument document = requireApproved(documentId);
        RechnungPilotSendResponse response = rechnungPilotClient.send(RechnungPilotExport.from(document));
        audit(document, response.replayed()
                ? "DOCUMENT_SENT_RECHNUNGPILOT_REPLAYED"
                : "DOCUMENT_SENT_RECHNUNGPILOT");
        return response;
    }

    @Transactional
    public String exportCsv(List<Long> documentIds) {
        if (documentIds == null || documentIds.isEmpty()) {
            throw new IllegalArgumentException("At least one document id is required");
        }
        StringBuilder csv = new StringBuilder();
        csv.append("documentId,invoiceNumber,issuer,client,invoiceDate,dueDate,currency,baseAmount,taxAmount,totalAmount,paymentIban,qrIban,paymentReference,referenceType,validationScore\n");
        for (Long documentId : documentIds) {
            InvoiceDocument document = requireApproved(documentId);
            var invoice = document.getInvoice();
            csv.append(document.getId()).append(',')
                    .append(cell(invoice.getInvoiceNumber())).append(',')
                    .append(cell(invoice.getIssuer())).append(',')
                    .append(cell(invoice.getClient())).append(',')
                    .append(cell(invoice.getInvoiceDate())).append(',')
                    .append(cell(invoice.getDueDate())).append(',')
                    .append(cell(invoice.getCurrency())).append(',')
                    .append(invoice.getBaseAmount()).append(',')
                    .append(invoice.getTaxAmount()).append(',')
                    .append(invoice.getTotalAmount()).append(',')
                    .append(cell(invoice.getPaymentIban())).append(',')
                    .append(cell(invoice.getQrIban())).append(',')
                    .append(cell(invoice.getPaymentReference())).append(',')
                    .append(cell(invoice.getReferenceType())).append(',')
                    .append(invoice.getValidationScore()).append('\n');
            audit(document, "DOCUMENT_EXPORTED_CSV");
        }
        return csv.toString();
    }

    private InvoiceDocument requireApproved(Long documentId) {
        InvoiceDocument document = documentRepository.findByIdAndCompanyId(documentId, currentUser.companyId())
                .orElseThrow(() -> new ResourceNotFoundException(documentId));
        if (document.getStatus() != DocumentStatus.APPROVED || document.getInvoice() == null) {
            throw new ConflictException("Only approved documents can be exported");
        }
        return document;
    }

    private void audit(InvoiceDocument document, String action) {
        auditService.record(document.getCompany(),
                userAccountRepository.getReferenceById(currentUser.require().userId()),
                action, "DOCUMENT", document.getId(), document.getOriginalFilename());
    }

    private String cell(Object value) {
        if (value == null) {
            return "";
        }
        String text = value.toString().replace("\"", "\"\"");
        return text.contains(",") || text.contains("\"") || text.contains("\n")
                ? "\"" + text + "\""
                : text;
    }
}
