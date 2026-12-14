package com.medassist.auth.service.impl;

import com.medassist.auth.model.PasswordResetToken;
import com.medassist.auth.repository.PasswordResetTokenRepository;
import com.medassist.common.exception.BadRequestException;
import com.medassist.security.JwtTokenProvider;
import com.medassist.user.model.User;
import com.medassist.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthPasswordResetTest {

    @Test
    void resetPassword_validTokenUpdatesPasswordAndEnforcesSingleUse() {
        UserRepository userRepo = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        PasswordResetTokenRepository tokenRepo = mock(PasswordResetTokenRepository.class);

        AuthServiceImpl service = new AuthServiceImpl(
                userRepo, encoder, mock(JwtTokenProvider.class), mock(AuthenticationManager.class));
        service.setPasswordResetTokenRepository(tokenRepo);

        String rawToken = "valid-reset-token-123";
        PasswordResetToken stored = PasswordResetToken.builder()
                .id("t1")
                .tokenHash(AuthServiceImpl.sha256Hex(rawToken))
                .userId("u1")
                .expiresAt(Instant.now().plusSeconds(600))
                .used(false)
                .build();
        User user = User.builder().id("u1").email("user@example.com").password("old-hash").build();

        when(tokenRepo.findByTokenHash(stored.getTokenHash())).thenReturn(Optional.of(stored));
        when(userRepo.findById("u1")).thenReturn(Optional.of(user));
        when(encoder.encode("NewSecure1@")).thenReturn("new-hash");

        service.resetPassword(rawToken, "NewSecure1@");

        assertEquals("new-hash", user.getPassword());
        assertTrue(stored.isUsed());
        verify(userRepo).save(user);
        verify(tokenRepo).save(stored);

        // Single-use enforcement: second attempt with same token must fail
        assertThrows(BadRequestException.class, () -> service.resetPassword(rawToken, "AnotherPass1@"));
    }

    @Test
    void resetPassword_expiredOrUnknownTokenThrowsBadRequest() {
        UserRepository userRepo = mock(UserRepository.class);
        PasswordResetTokenRepository tokenRepo = mock(PasswordResetTokenRepository.class);

        AuthServiceImpl service = new AuthServiceImpl(
                userRepo, mock(PasswordEncoder.class), mock(JwtTokenProvider.class), mock(AuthenticationManager.class));
        service.setPasswordResetTokenRepository(tokenRepo);

        String expiredToken = "expired-token";
        PasswordResetToken expired = PasswordResetToken.builder()
                .tokenHash(AuthServiceImpl.sha256Hex(expiredToken))
                .userId("u1")
                .expiresAt(Instant.now().minusSeconds(60))
                .used(false)
                .build();
        when(tokenRepo.findByTokenHash(expired.getTokenHash())).thenReturn(Optional.of(expired));
        when(tokenRepo.findByTokenHash(AuthServiceImpl.sha256Hex("unknown"))).thenReturn(Optional.empty());

        assertThrows(BadRequestException.class, () -> service.resetPassword(expiredToken, "NewSecure1@"));
        assertThrows(BadRequestException.class, () -> service.resetPassword("unknown", "NewSecure1@"));
    }
}
