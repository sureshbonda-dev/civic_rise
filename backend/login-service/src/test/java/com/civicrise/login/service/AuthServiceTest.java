package com.civicrise.login.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import com.civicrise.login.dto.AuthDtos.AuthResponse;
import com.civicrise.login.dto.AuthDtos.LoginRequest;
import com.civicrise.login.model.UserAccount;
import com.civicrise.login.model.UserAccount.Role;
import com.civicrise.login.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock private UserAccountRepository users;
    @Mock private PasswordEncoder passwords;
    @Mock private JwtEncoder jwtEncoder;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(users, passwords, jwtEncoder, "civicrise-test", 60);
    }

    @Test
    void loginNormalizesEmailAndReturnsAccessTokenForValidCredentials() {
        UserAccount account = new UserAccount("citizen-1", "Asha Rao", "asha@example.org",
                "stored-hash", Role.CITIZEN, Instant.parse("2026-01-01T00:00:00Z"));
        when(users.findByEmail("asha@example.org")).thenReturn(Optional.of(account));
        when(passwords.matches("correct-password", "stored-hash")).thenReturn(true);
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(
                Jwt.withTokenValue("test.signed.token").header("alg", "HS256")
                        .claim("sub", "citizen-1").build());

        AuthResponse response = authService.login(new LoginRequest(" ASHA@Example.org ", "correct-password"));

        assertEquals("test.signed.token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals("CITIZEN", response.user().role());
        assertEquals("asha@example.org", response.user().email());
        verify(users).findByEmail("asha@example.org");
    }

    @Test
    void loginRejectsInvalidPasswordWithoutIssuingToken() {
        UserAccount account = new UserAccount("citizen-1", "Asha Rao", "asha@example.org",
                "stored-hash", Role.CITIZEN, Instant.parse("2026-01-01T00:00:00Z"));
        when(users.findByEmail("asha@example.org")).thenReturn(Optional.of(account));
        when(passwords.matches("wrong-password", "stored-hash")).thenReturn(false);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> authService.login(new LoginRequest("asha@example.org", "wrong-password")));

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
        assertTrue(error.getReason().contains("email or password"));
        verify(jwtEncoder, never()).encode(any(JwtEncoderParameters.class));
    }
}
