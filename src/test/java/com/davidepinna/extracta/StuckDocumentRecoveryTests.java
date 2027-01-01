package com.davidepinna.extracta;

import com.davidepinna.extracta.dto.RegisterRequest;
import com.davidepinna.extracta.model.DocumentStatus;
import com.davidepinna.extracta.model.UserRole;
import com.davidepinna.extracta.repository.InvoiceDocumentRepository;
import com.davidepinna.extracta.security.AuthenticatedUser;
import com.davidepinna.extracta.service.AuthService;
import com.davidepinna.extracta.service.DocumentService;
import com.davidepinna.extracta.service.StuckDocumentRecoveryJob;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class StuckDocumentRecoveryTests {

    @MockitoBean
    private ChatModel chatModel;

    @Autowired
    private AuthService authService;
    @Autowired
    private DocumentService documentService;
    @Autowired
    private InvoiceDocumentRepository documentRepository;
    @Autowired
    private StuckDocumentRecoveryJob recoveryJob;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void documentStuckBeyondMaxAttemptsIsFailed() {
        var owner = authService.register(new RegisterRequest(
                "Café Limmat", "Davide", "stuck@example.ch", "strong-password-123"));
        authenticate(owner.userId(), owner.companyId(), owner.email(), owner.role());
        var uploaded = documentService.upload(new MockMultipartFile(
                "file", "invoice.pdf", "application/pdf",
                "%PDF-1.7 synthetic".getBytes(StandardCharsets.UTF_8)));

        var document = documentRepository.findById(uploaded.id()).orElseThrow();
        document.setStatus(DocumentStatus.PROCESSING);
        document.setAttemptCount(3);
        documentRepository.saveAndFlush(document);

        int recovered = recoveryJob.recoverStuckDocuments(Instant.now().plus(16, ChronoUnit.MINUTES));

        assertEquals(1, recovered);
        var after = documentService.get(uploaded.id());
        assertEquals(DocumentStatus.FAILED, after.status());
        assertEquals("Processing timed out after 3 attempts", after.errorMessage());
    }

    private void authenticate(Long userId, Long companyId, String email, UserRole role) {
        var user = new AuthenticatedUser(userId, companyId, email, role);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }
}
