package com.davidepinna.extracta;

import com.davidepinna.extracta.dto.RegisterRequest;
import com.davidepinna.extracta.exception.ResourceNotFoundException;
import com.davidepinna.extracta.model.DocumentStatus;
import com.davidepinna.extracta.model.UserRole;
import com.davidepinna.extracta.security.AuthenticatedUser;
import com.davidepinna.extracta.service.AuthService;
import com.davidepinna.extracta.service.DocumentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DocumentServiceTests {

    @MockitoBean
    private ChatModel chatModel;

    @Autowired
    private AuthService authService;
    @Autowired
    private DocumentService documentService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void uploadDeduplicatesByCompanyAndRejectsNonPdf() {
        var cafe = authService.register(new RegisterRequest(
                "Café Limmat", "Davide", "docs-cafe@example.ch", "strong-password-123"));
        var blumen = authService.register(new RegisterRequest(
                "Blumen Höngg", "Anna", "docs-blumen@example.ch", "strong-password-123"));
        byte[] pdf = "%PDF-1.7 synthetic invoice".getBytes(StandardCharsets.UTF_8);

        authenticate(cafe.userId(), cafe.companyId(), cafe.email(), cafe.role());
        var first = documentService.upload(new MockMultipartFile(
                "file", "../invoice.pdf", "application/pdf", pdf));
        var duplicate = documentService.upload(new MockMultipartFile(
                "file", "copy.pdf", "application/pdf", pdf));

        assertFalse(first.duplicate());
        assertTrue(duplicate.duplicate());
        assertEquals(first.id(), duplicate.id());
        assertEquals("invoice.pdf", first.originalFilename());
        assertEquals(DocumentStatus.UPLOADED, first.status());
        assertEquals(64, first.sha256().length());
        assertThrows(IllegalArgumentException.class, () -> documentService.upload(new MockMultipartFile(
                "file", "fake.pdf", "application/pdf", "not a pdf".getBytes(StandardCharsets.UTF_8))));

        authenticate(blumen.userId(), blumen.companyId(), blumen.email(), blumen.role());
        assertTrue(documentService.list(null, PageRequest.of(0, 10)).isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> documentService.get(first.id()));

        var samePdfOtherCompany = documentService.upload(new MockMultipartFile(
                "file", "invoice.pdf", "application/pdf", pdf));
        assertFalse(samePdfOtherCompany.duplicate());
    }

    private void authenticate(Long userId, Long companyId, String email, UserRole role) {
        var user = new AuthenticatedUser(userId, companyId, email, role);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }
}
