package com.davidepinna.extracta;

import com.davidepinna.extracta.dto.RegisterRequest;
import com.davidepinna.extracta.model.DocumentStatus;
import com.davidepinna.extracta.model.UserRole;
import com.davidepinna.extracta.security.AuthenticatedUser;
import com.davidepinna.extracta.service.AuthService;
import com.davidepinna.extracta.service.DocumentProcessingService;
import com.davidepinna.extracta.service.DocumentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DocumentProcessingTests {

    @MockitoBean
    private ChatModel chatModel;

    @Autowired
    private AuthService authService;
    @Autowired
    private DocumentService documentService;
    @Autowired
    private DocumentProcessingService processingService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void processingExtractsInvoiceAndMovesDocumentToReview() {
        var owner = authService.register(new RegisterRequest(
                "Café Limmat", "Davide", "processing@example.ch", "strong-password-123"));
        authenticate(owner.userId(), owner.companyId(), owner.email(), owner.role());

        String json = """
                {
                  "issuer": "Supplier AG",
                  "issuerId": "CHE-123.456.789",
                  "client": "Café Limmat GmbH",
                  "clientId": null,
                  "date": "2027-01-01",
                  "invNum": "2027-0001",
                  "lines": [{"desc": "Coffee beans", "price": 100.00, "qty": 2, "total": 200.00}],
                  "base": 200.00,
                  "tax": 7.50,
                  "total": 207.50,
                  "currency": "CHF"
                }
                """;
        when(chatModel.call(any(Prompt.class)))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage(json)))));

        var uploaded = documentService.upload(new MockMultipartFile(
                "file", "invoice.pdf", "application/pdf", minimalPdf("Supplier AG invoice 207.50 CHF")));
        processingService.processNow(uploaded.id());

        var processed = documentService.get(uploaded.id());
        assertEquals(DocumentStatus.NEEDS_REVIEW, processed.status());
        assertEquals(1, processed.attemptCount());
        assertNotNull(processed.invoiceId());
    }

    @Test
    void invalidPdfContentMovesDocumentToFailedWithReadableError() {
        var owner = authService.register(new RegisterRequest(
                "Blumen Höngg", "Anna", "failed-doc@example.ch", "strong-password-123"));
        authenticate(owner.userId(), owner.companyId(), owner.email(), owner.role());

        var uploaded = documentService.upload(new MockMultipartFile(
                "file", "broken.pdf", "application/pdf",
                "%PDF-1.7 not a real pdf".getBytes(StandardCharsets.UTF_8)));
        processingService.processNow(uploaded.id());

        var processed = documentService.get(uploaded.id());
        assertEquals(DocumentStatus.FAILED, processed.status());
        assertTrue(processed.errorMessage().contains("Could not read the PDF"));
    }

    private byte[] minimalPdf(String text) {
        String stream = "BT /F1 12 Tf 72 720 Td (" + text + ") Tj ET";
        String pdf = "%PDF-1.4\n"
                + "1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n"
                + "2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n"
                + "3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] "
                + "/Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >> endobj\n"
                + "4 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj\n"
                + "5 0 obj << /Length " + stream.length() + " >> stream\n"
                + stream + "\nendstream endobj\n"
                + "trailer << /Root 1 0 R >>\n%%EOF";
        return pdf.getBytes(StandardCharsets.UTF_8);
    }

    private void authenticate(Long userId, Long companyId, String email, UserRole role) {
        var user = new AuthenticatedUser(userId, companyId, email, role);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }
}
