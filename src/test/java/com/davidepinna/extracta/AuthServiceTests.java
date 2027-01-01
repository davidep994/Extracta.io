package com.davidepinna.extracta;

import com.davidepinna.extracta.dto.LoginRequest;
import com.davidepinna.extracta.dto.RegisterRequest;
import com.davidepinna.extracta.exception.ConflictException;
import com.davidepinna.extracta.exception.UnauthorizedException;
import com.davidepinna.extracta.model.UserRole;
import com.davidepinna.extracta.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuthServiceTests {

    @MockitoBean
    private ChatModel chatModel;

    @Autowired
    private AuthService authService;

    @Test
    void registerCreatesCompanyOwnerAndLoginWorks() {
        var registered = authService.register(new RegisterRequest(
                "Café Limmat GmbH", "Davide Pinna", "davide@example.ch", "strong-password-123"));

        assertEquals(UserRole.OWNER, registered.role());
        assertEquals("Café Limmat GmbH", registered.companyName());
        assertFalse(registered.token().isBlank());

        var loggedIn = authService.login(new LoginRequest("DAVIDE@example.ch", "strong-password-123"));
        assertEquals(registered.userId(), loggedIn.userId());
        assertEquals(registered.companyId(), loggedIn.companyId());
    }

    @Test
    void duplicateEmailAndWrongPasswordAreRejected() {
        authService.register(new RegisterRequest(
                "Blumen Höngg", "Anna", "anna@example.ch", "strong-password-123"));

        assertThrows(ConflictException.class, () -> authService.register(new RegisterRequest(
                "Other Company", "Anna Two", "anna@example.ch", "strong-password-456")));
        assertThrows(UnauthorizedException.class, () -> authService.login(
                new LoginRequest("anna@example.ch", "wrong-password")));
    }
}
