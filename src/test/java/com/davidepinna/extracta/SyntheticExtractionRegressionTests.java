package com.davidepinna.extracta;

import com.davidepinna.extracta.dto.InvoiceLineRecord;
import com.davidepinna.extracta.dto.InvoiceResponseRecord;
import com.davidepinna.extracta.dto.RegisterRequest;
import com.davidepinna.extracta.model.UserRole;
import com.davidepinna.extracta.model.ValidationStatus;
import com.davidepinna.extracta.security.AuthenticatedUser;
import com.davidepinna.extracta.service.AuthService;
import com.davidepinna.extracta.service.ExtractionService;
import com.davidepinna.extracta.service.SwissInvoiceValidator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SyntheticExtractionRegressionTests {

    @MockitoBean
    private ChatModel chatModel;

    @Autowired
    private AuthService authService;
    @Autowired
    private ExtractionService extractionService;
    @Autowired
    private SwissInvoiceValidator validator;
    @Autowired
    private com.davidepinna.extracta.repository.CompanyRepository companyRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void syntheticDatasetExtractsAndValidatesAsExpected() throws Exception {
        var owner = authService.register(new RegisterRequest(
                "Café Limmat", "Davide", "dataset@example.ch", "strong-password-123"));
        authenticate(owner.userId(), owner.companyId(), owner.email(), owner.role());

        try (var reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource("extraction/synthetic-invoices.jsonl").getInputStream(),
                StandardCharsets.UTF_8))) {
            String line;
            int count = 0;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                JsonNode testCase = objectMapper.readTree(line);
                JsonNode expected = testCase.get("expected");
                InvoiceResponseRecord modelOutput = new InvoiceResponseRecord(
                        text(expected, "issuer"),
                        null,
                        text(expected, "client"),
                        null,
                        "2027-01-01",
                        "2027-01-31",
                        text(expected, "invNum"),
                        List.of(new InvoiceLineRecord("Synthetic line",
                                decimal(expected, "base"), 1, decimal(expected, "base"))),
                        decimal(expected, "base"),
                        decimal(expected, "tax"),
                        decimal(expected, "total"),
                        text(expected, "currency"),
                        text(expected, "paymentIban"),
                        text(expected, "qrIban"),
                        text(expected, "paymentReference"),
                        text(expected, "referenceType"));
                when(chatModel.call(any(Prompt.class))).thenReturn(new ChatResponse(
                        List.of(new Generation(new AssistantMessage(objectMapper.writeValueAsString(modelOutput))))));

                var extracted = extractionService.extractInvoiceFromText(
                        testCase.get("text").asText(),
                        companyRepository.getReferenceById(owner.companyId()));
                var validation = validator.validate(extracted.invoice());
                assertEquals(ValidationStatus.valueOf(testCase.get("expectedValidation").asText()),
                        validation.status(), testCase.get("name").asText());
                count++;
            }
            assertEquals(3, count);
        }
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private BigDecimal decimal(JsonNode node, String field) {
        return new BigDecimal(node.get(field).asText());
    }

    private void authenticate(Long userId, Long companyId, String email, UserRole role) {
        var user = new AuthenticatedUser(userId, companyId, email, role);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }
}
