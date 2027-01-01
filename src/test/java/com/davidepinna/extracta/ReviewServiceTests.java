package com.davidepinna.extracta;

import com.davidepinna.extracta.dto.RegisterRequest;
import com.davidepinna.extracta.dto.RejectDocumentRequest;
import com.davidepinna.extracta.dto.UpdateInvoiceRequest;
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
import com.davidepinna.extracta.service.ReviewService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ReviewServiceTests {

    @MockitoBean
    private ChatModel chatModel;

    @Autowired private AuthService authService;
    @Autowired private ReviewService reviewService;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private UserAccountRepository userAccountRepository;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private InvoiceDocumentRepository documentRepository;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void correctionRevalidatesAndApprovalWorks() {
        var owner = authService.register(new RegisterRequest(
                "Café Limmat", "Davide", "review@example.ch", "strong-password-123"));
        authenticate(owner.userId(), owner.companyId(), owner.email(), owner.role());
        Long documentId = createDocument(owner.companyId(), owner.userId(), new BigDecimal("999.00"));

        assertEquals(1, reviewService.queue(PageRequest.of(0, 10)).getTotalElements());
        assertThrows(ConflictException.class, () -> reviewService.approve(documentId));

        var corrected = reviewService.update(documentId, updateRequest(new BigDecimal("216.20")));
        assertEquals("VALID", corrected.validation().status().name());
        assertFalse(corrected.corrections().isEmpty());

        var approved = reviewService.approve(documentId);
        assertEquals(DocumentStatus.APPROVED, approved.status());
    }

    @Test
    void rejectionStoresReason() {
        var owner = authService.register(new RegisterRequest(
                "Blumen Höngg", "Anna", "reject@example.ch", "strong-password-123"));
        authenticate(owner.userId(), owner.companyId(), owner.email(), owner.role());
        Long documentId = createDocument(owner.companyId(), owner.userId(), new BigDecimal("216.20"));

        var rejected = reviewService.reject(documentId, new RejectDocumentRequest("Duplicate supplier invoice"));
        assertEquals(DocumentStatus.REJECTED, rejected.status());
        assertEquals("Duplicate supplier invoice", reviewService.detail(documentId).reviewNote());
    }

    private Long createDocument(Long companyId, Long userId, BigDecimal total) {
        Invoice invoice = new Invoice();
        invoice.setCompany(companyRepository.getReferenceById(companyId));
        invoice.setIssuer("Supplier AG");
        invoice.setClient("Café Limmat GmbH");
        invoice.setInvoiceDate("2027-01-01");
        invoice.setDueDate(LocalDate.of(2027, 1, 31));
        invoice.setInvoiceNumber("2027-0001");
        invoice.setBaseAmount(new BigDecimal("200.00"));
        invoice.setTaxAmount(new BigDecimal("16.20"));
        invoice.setTotalAmount(total);
        invoice.setCurrency("CHF");
        invoice.setPaymentIban("CH9300762011623852957");
        invoice.addLine(new InvoiceLine("Coffee beans", new BigDecimal("100.00"), 2, new BigDecimal("200.00")));
        invoiceRepository.save(invoice);

        InvoiceDocument document = new InvoiceDocument();
        document.setCompany(companyRepository.getReferenceById(companyId));
        document.setUploadedBy(userAccountRepository.getReferenceById(userId));
        document.setInvoice(invoice);
        document.setOriginalFilename("invoice.pdf");
        document.setContentType("application/pdf");
        document.setSizeBytes(100);
        document.setSha256("a".repeat(64));
        document.setStatus(DocumentStatus.NEEDS_REVIEW);
        document.setExtractedText("Supplier AG invoice");
        return documentRepository.save(document).getId();
    }

    private UpdateInvoiceRequest updateRequest(BigDecimal total) {
        return new UpdateInvoiceRequest(
                "Supplier AG", null, "Café Limmat GmbH", null,
                "2027-01-01", LocalDate.of(2027, 1, 31), "2027-0001",
                new BigDecimal("200.00"), new BigDecimal("16.20"), total, "CHF",
                "CH93 0076 2011 6238 5295 7", null, null, "NON",
                List.of(new UpdateInvoiceRequest.Line(
                        "Coffee beans", new BigDecimal("100.00"), 2, new BigDecimal("200.00"))));
    }

    private void authenticate(Long userId, Long companyId, String email, UserRole role) {
        var user = new AuthenticatedUser(userId, companyId, email, role);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }
}
