package com.davidepinna.extracta;

import com.davidepinna.extracta.dto.CreateMemberRequest;
import com.davidepinna.extracta.dto.RegisterRequest;
import com.davidepinna.extracta.exception.ForbiddenException;
import com.davidepinna.extracta.model.UserRole;
import com.davidepinna.extracta.repository.AuditLogRepository;
import com.davidepinna.extracta.security.AuthenticatedUser;
import com.davidepinna.extracta.service.AuthService;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MemberManagementTests {

    @MockitoBean
    private ChatModel chatModel;

    @Autowired
    private AuthService authService;
    @Autowired
    private AuditLogRepository auditLogRepository;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void ownerCreatesReviewerAndReviewerCannotCreateMembers() {
        var owner = authService.register(new RegisterRequest(
                "Café Limmat", "Davide", "owner@example.ch", "strong-password-123"));
        authenticate(owner.userId(), owner.companyId(), owner.email(), owner.role());

        var reviewer = authService.createMember(new CreateMemberRequest(
                "Anna Reviewer", "anna@example.ch", "strong-password-456", UserRole.REVIEWER));

        assertEquals(UserRole.REVIEWER, reviewer.role());
        assertEquals(owner.companyId(), reviewer.companyId());
        assertEquals(2, authService.listMembers().size());
        assertEquals(1, auditLogRepository.countByCompanyIdAndAction(owner.companyId(), "MEMBER_CREATED"));

        authenticate(reviewer.id(), reviewer.companyId(), reviewer.email(), reviewer.role());
        assertEquals("anna@example.ch", authService.me().email());
        assertThrows(ForbiddenException.class, () -> authService.createMember(new CreateMemberRequest(
                "Third User", "third@example.ch", "strong-password-789", UserRole.REVIEWER)));
    }

    private void authenticate(Long userId, Long companyId, String email, UserRole role) {
        var user = new AuthenticatedUser(userId, companyId, email, role);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }
}
