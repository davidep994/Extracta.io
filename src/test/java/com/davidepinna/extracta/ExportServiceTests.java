package com.davidepinna.extracta;

import com.davidepinna.extracta.dto.RegisterRequest;
import com.davidepinna.extracta.exception.ConflictException;
import com.davidepinna.extracta.model.DocumentStatus;
import com.davidepinna.extracta.model.Invoice;
import com.davidepinna.extracta.model.InvoiceDocument;
import com.davidepinna.extracta.model.InvoiceLine;
import com.davidepinna.extracta.model.UserRole;
import com.davidepinna.extracta.repository.CompanyRepository;
import com.davidepinna.extracta.repository.InvoiceDocumentRepository;
import com.davidepinna.extracta.repository.InvoiceRepository;
import com.davidepinna.extracta.repository.UserAccountRepository;
import com.davidepinna.extracta.security.AuthenticatedUser;
import com.davidepinna.extracta.service.AuthService;
import com.davidepinna.extracta.service.ExportService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ExportServiceTests {

    @MockitoBean
    private ChatModel chatModel;

    @Autowired private AuthService authService;
    @Autowired private ExportService exportService;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private UserAccountRepository userAccountRepository;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private InvoiceDocumentRepository documentRepository;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void approvedDocumentExportsJsonCsvAndRechnungPilotPayload() {
        var owner = authService.register(new RegisterRequest(
                "Café Limmat", "Davide", "export@example.ch", "strong-password-123"));
        authenticate(owner.userId(), owner.companyId(), owner.email(), owner.role());
        Long approvedId = createDocument(owner.companyId(), owner.userId(), DocumentStatus.APPROVED, "b".repeat(64));
        Long reviewId = createDocument(owner.companyId(), owner.userId(), DocumentStatus.NEEDS_REVIEW, "c".repeat(64));

        var json = exportService.exportJson(approvedId);
        assertEquals("2027-0001", json.invoiceNumber());
        assertEquals(new BigDecimal("216.20"), json.totalAmount());

        var pilot = exportService.exportRechnungPilot(approvedId);
        assertEquals("Extracta", pilot.externalSource());
        assertEquals("Café Limmat GmbH", pilot.customer().name());
        assertEquals(new BigDecimal("216.20"), pilot.totals().grossAmount());

        String csv = exportService.exportCsv(List.of(approvedId));
        assertTrue(csv.contains("documentId,invoiceNumber"));
        assertTrue(csv.contains("2027-0001"));
        assertTrue(csv.contains("216.20"));

        assertThrows(ConflictException.class, () -> exportService.exportJson(reviewId));
    }

    private Long createDocument(Long companyId, Long userId, DocumentStatus status, String sha256) {
        Invoice invoice = new Invoice();
        invoice.setCompany(companyRepository.getReferenceById(companyId));
        invoice.setIssuer("Supplier AG");
        invoice.setClient("Café Limmat GmbH");
        invoice.setInvoiceDate("2027-01-01");
        invoice.setDueDate(LocalDate.of(2027, 1, 31));
        invoice.setInvoiceNumber("2027-0001");
        invoice.setBaseAmount(new BigDecimal("200.00"));
        invoice.setTaxAmount(new BigDecimal("16.20"));
        invoice.setTotalAmount(new BigDecimal("216.20"));
        invoice.setCurrency("CHF");
        invoice.setPaymentIban("CH9300762011623852957");
        invoice.setValidationScore(100);
        invoice.addLine(new InvoiceLine("Coffee beans", new BigDecimal("100.00"), 2, new BigDecimal("200.00")));
        invoiceRepository.save(invoice);

        InvoiceDocument document = new InvoiceDocument();
        document.setCompany(companyRepository.getReferenceById(companyId));
        document.setUploadedBy(userAccountRepository.getReferenceById(userId));
        document.setInvoice(invoice);
        document.setOriginalFilename("invoice.pdf");
        document.setContentType("application/pdf");
        document.setSizeBytes(100);
        document.setSha256(sha256);
        document.setStatus(status);
        document.setReviewedAt(Instant.now());
        return documentRepository.save(document).getId();
    }

    private void authenticate(Long userId, Long companyId, String email, UserRole role) {
        var user = new AuthenticatedUser(userId, companyId, email, role);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }
}
