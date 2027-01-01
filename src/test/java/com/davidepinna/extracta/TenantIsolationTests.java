package com.davidepinna.extracta;

import com.davidepinna.extracta.dto.RegisterRequest;
import com.davidepinna.extracta.dto.TaskRequestDTO;
import com.davidepinna.extracta.exception.ResourceNotFoundException;
import com.davidepinna.extracta.model.ExtractionType;
import com.davidepinna.extracta.model.Invoice;
import com.davidepinna.extracta.repository.CompanyRepository;
import com.davidepinna.extracta.repository.InvoiceRepository;
import com.davidepinna.extracta.security.AuthenticatedUser;
import com.davidepinna.extracta.service.AuthService;
import com.davidepinna.extracta.service.ExtractionService;
import com.davidepinna.extracta.service.ExtractionTaskService;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TenantIsolationTests {

    @MockitoBean
    private ChatModel chatModel;

    @Autowired
    private AuthService authService;
    @Autowired
    private ExtractionTaskService taskService;
    @Autowired
    private ExtractionService extractionService;
    @Autowired
    private InvoiceRepository invoiceRepository;
    @Autowired
    private CompanyRepository companyRepository;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void tasksAndInvoicesAreIsolatedByCompany() {
        var cafe = authService.register(new RegisterRequest(
                "Café Limmat", "Davide", "cafe@example.ch", "strong-password-123"));
        var blumen = authService.register(new RegisterRequest(
                "Blumen Höngg", "Anna", "blumen@example.ch", "strong-password-123"));

        authenticate(cafe.userId(), cafe.companyId(), cafe.email(), cafe.role());
        TaskRequestDTO dto = new TaskRequestDTO();
        dto.setName("Find emails");
        dto.setRawContent("Contact davide@example.ch");
        dto.setType(ExtractionType.EMAIL);
        var task = taskService.createTask(dto);

        Invoice invoice = new Invoice();
        invoice.setCompany(companyRepository.getReferenceById(cafe.companyId()));
        invoice.setIssuer("Supplier AG");
        invoice.setTotalAmount(new BigDecimal("207.50"));
        invoice.setCurrency("CHF");
        invoiceRepository.save(invoice);

        authenticate(blumen.userId(), blumen.companyId(), blumen.email(), blumen.role());
        assertTrue(taskService.getAllTasks(PageRequest.of(0, 10)).isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> taskService.getTaskById(task.getId()));
        assertThrows(ResourceNotFoundException.class, () -> taskService.deleteTask(task.getId()));
        assertTrue(extractionService.getAllInvoices().isEmpty());

        authenticate(cafe.userId(), cafe.companyId(), cafe.email(), cafe.role());
        assertEquals(1, taskService.getAllTasks(PageRequest.of(0, 10)).getTotalElements());
        assertEquals(1, extractionService.getAllInvoices().size());
    }

    private void authenticate(Long userId, Long companyId, String email,
                              com.davidepinna.extracta.model.UserRole role) {
        var user = new AuthenticatedUser(userId, companyId, email, role);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }
}
